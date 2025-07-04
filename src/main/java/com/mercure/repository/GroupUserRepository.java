package com.mercure.repository;

import com.mercure.entity.GroupEntity;
import com.mercure.entity.GroupUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupUserRepository extends JpaRepository<GroupUser, Long> {

    // Find all group-user mappings for a specific group
    List<GroupUser> findByGroupMapping(GroupEntity group);

    // Alternative query if you need more control
    @Query("SELECT gu FROM GroupUser gu WHERE gu.groupMapping = :group")
    List<GroupUser> findUsersInGroup(@Param("group") GroupEntity group);
}
