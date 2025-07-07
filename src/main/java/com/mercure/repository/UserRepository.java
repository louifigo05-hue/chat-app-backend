package com.mercure.repository;

import com.mercure.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Integer> {

    // Changed from getUserByFirstNameOrMail to getUserByFirstNameOrEmail
    UserEntity getUserByFirstNameOrEmail(String firstName, String email);

    @Query(value = "SELECT u.firstname, u.lastname FROM user u WHERE u.id = :userId", nativeQuery = true)
    String getUsernameByUserId(@Param(value = "userId") int id);

    @Query(value = "SELECT u.firstname FROM user u WHERE u.id = :userId", nativeQuery = true)
    String getFirstNameByUserId(@Param(value = "userId") int id);

    @Query(value = "SELECT u.firstname FROM user u WHERE u.wstoken = :token", nativeQuery = true)
    String getUsernameWithWsToken(@Param(value = "token") String token);

    @Query(value = "SELECT u.id FROM user u WHERE u.wstoken = :token", nativeQuery = true)
    int getUserIdWithWsToken(@Param(value = "token") String token);

    @Query(value = "SELECT * FROM user u WHERE u.id NOT IN :ids", nativeQuery = true)
    List<UserEntity> getAllUsersNotAlreadyInConversation(@Param(value = "ids") int[] ids);

    // Changed from countAllByFirstNameOrMail to countAllByFirstNameOrEmail
    int countAllByFirstNameOrEmail(String firstName, String email);

    int countAllByShortUrl(String shortUrl);

    boolean existsByEmail(String email);
}