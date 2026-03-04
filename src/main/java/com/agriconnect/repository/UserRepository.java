package com.agriconnect.repository;

import com.agriconnect.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByIdNotAndRoleOrderByNameAsc(Long id, User.Role role);
    List<User> findByIdNotOrderByNameAsc(Long id);
    List<User> findByNameContainingIgnoreCaseAndIdNot(String name, Long id);
    Optional<User> findByResetToken(String resetToken);
}
