package com.campusflow.campusflow.repository;

import com.campusflow.campusflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import com.campusflow.campusflow.enums.Role;
import com.campusflow.campusflow.enums.AccountStatus;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    List<User> findByRoleAndAccountStatusOrderByNameAsc(
        Role role,
        AccountStatus accountStatus
);
}
