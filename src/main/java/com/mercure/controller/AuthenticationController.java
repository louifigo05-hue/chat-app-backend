package com.mercure.controller;

import com.mercure.dto.AuthUserDTO;
import com.mercure.dto.JwtDTO;
import com.mercure.dto.UserDTO;
import com.mercure.dto.UserRegistrationDTO;
import com.mercure.entity.GroupEntity;
import com.mercure.entity.GroupUser;
import com.mercure.entity.UserEntity;
import com.mercure.mapper.UserMapper;
import com.mercure.repository.GroupRepository;
import com.mercure.repository.GroupUserRepository;
import com.mercure.service.CustomUserDetailsService;
import com.mercure.service.GroupService;
import com.mercure.service.UserService;
import com.mercure.utils.JwtUtil;
import com.mercure.utils.StaticVariable;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping(value = "/api")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"}, allowCredentials = "true")
public class AuthenticationController {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationController.class);

    @Autowired private AuthenticationManager authenticationManager;
    @Autowired private JwtUtil jwtTokenUtil;
    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private UserMapper userMapper;
    @Autowired private UserService userService;
    @Autowired private GroupService groupService;
    @Autowired private GroupRepository groupRepository;
    @Autowired private GroupUserRepository groupUserRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @PostMapping(value = "/auth")
    public AuthUserDTO createAuthenticationToken(@RequestBody JwtDTO authenticationRequest,
                                                 HttpServletResponse response,
                                                 HttpServletRequest request) throws Exception {
        log.info("Login attempt for user: {}", authenticationRequest.getUsername());
        authenticate(authenticationRequest.getUsername(), authenticationRequest.getPassword());

        UserDetails userDetails = userDetailsService.loadUserByUsername(authenticationRequest.getUsername());
        UserEntity user = userService.findByNameOrEmail(authenticationRequest.getUsername(), authenticationRequest.getUsername());

        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        }

        String token = jwtTokenUtil.generateToken(userDetails);

        if (token == null || token.split("\\.").length != 3) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Token generation failed");
        }

        Cookie jwtAuthToken = new Cookie(StaticVariable.SECURE_COOKIE, token);
        jwtAuthToken.setHttpOnly(true);
        jwtAuthToken.setSecure(request.isSecure()); // Secure flag depending on HTTPS
        jwtAuthToken.setPath("/");
        jwtAuthToken.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(jwtAuthToken);

        return userMapper.toLightUserDTO(user);
    }

    @PostMapping(value = "/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie(StaticVariable.SECURE_COOKIE, null);
        cookie.setHttpOnly(true);
        cookie.setSecure(false);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/fetch")
    public AuthUserDTO fetchInformation(HttpServletRequest request) {
        return userMapper.toLightUserDTO(getUserEntity(request));
    }

    @PostMapping(value = "/create")
    public String createGroupChat(HttpServletRequest request, @RequestBody String payload) throws ParseException {
        UserEntity user = getUserEntity(request);
        JSONParser parser = new JSONParser();
        JSONObject json = (JSONObject) parser.parse(payload);
        GroupUser groupUser = groupService.createGroup(user.getId(), (String) json.get("name"));
        return groupUser.getGroupMapping().getUrl();
    }

    @PostMapping("/auth/register")
    public ResponseEntity<?> registerUser(@RequestBody UserRegistrationDTO dto) {
        log.info("Registering new user: {}", dto.getEmail());

        if (userService.existsByEmail(dto.getEmail())) {
            return ResponseEntity.badRequest().body("Email already exists");
        }

        UserEntity user = new UserEntity();
        user.setFirstName(dto.getFirstname());
        user.setLastName(dto.getLastname());
        user.setMail(dto.getEmail());
        user.setPassword(passwordEncoder.encode(dto.getPassword())); // FIX: encode password

        user.setAccountNonExpired(true);
        user.setAccountNonLocked(true);
        user.setCredentialsNonExpired(true);
        user.setEnabled(true);
        user.setRole(1);

        UserEntity savedUser = userService.save(user);
        log.info("User registered successfully: {}", savedUser.getId());

        // Return DTO instead of full entity
        return ResponseEntity.ok(userMapper.toLightUserDTO(savedUser));
    }

    @GetMapping("/users/group/{url}")
    public List<UserDTO> getGroupUsers(@PathVariable String url) {
        GroupEntity group = groupRepository.findByUrl(url)
                .orElseThrow(() -> new RuntimeException("Group not found"));
        return groupUserRepository.findByGroupMapping(group).stream()
                .map(gu -> userMapper.toUserDTO(gu.getUser()))
                .collect(Collectors.toList());
    }

    private void authenticate(String username, String password) throws Exception {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        } catch (DisabledException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "USER_DISABLED");
        } catch (BadCredentialsException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        }
    }

    private UserEntity getUserEntity(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, StaticVariable.SECURE_COOKIE);
        if (cookie != null) {
            try {
                String username = jwtTokenUtil.getUserNameFromJwtToken(cookie.getValue());
                return userService.findByNameOrEmail(username, username);
            } catch (Exception e) {
                log.warn("Invalid JWT token in cookie: {}", e.getMessage());
            }
        }
        return new UserEntity();
    }

    // === Aliases / debug endpoints remain unchanged ===
    @PostMapping(value = "/auth/login")
    public AuthUserDTO loginEndpoint(@RequestBody JwtDTO authenticationRequest,
                                     HttpServletResponse response,
                                     HttpServletRequest request) throws Exception {
        return createAuthenticationToken(authenticationRequest, response, request);
    }

    @PostMapping(value = "/auth/test")
    public ResponseEntity<String> testLogin(@RequestBody JwtDTO authenticationRequest) {
        return ResponseEntity.ok("Test endpoint - use /api/auth for login");
    }

    @GetMapping(value = "/auth/test")
    public ResponseEntity<String> testAuthEndpoint() {
        return ResponseEntity.ok("Auth test endpoint is working!");
    }

    @GetMapping("/debug/token")
    public ResponseEntity<Map<String, Object>> debugToken(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        Cookie cookie = WebUtils.getCookie(request, StaticVariable.SECURE_COOKIE);
        if (cookie != null) {
            String token = cookie.getValue();
            response.put("hasCookieToken", true);
            response.put("tokenLength", token.length());
            response.put("tokenParts", token.split("\\.").length);
            response.put("tokenPreview", token.substring(0, Math.min(20, token.length())) + "...");
        } else {
            response.put("hasCookieToken", false);
        }
        return ResponseEntity.ok(response);
    }
}
