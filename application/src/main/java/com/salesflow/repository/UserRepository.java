package com.salesflow.repository;

import com.salesflow.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
    List<User> findByManagerId(Long managerId);
    List<User> findByActiveTrueOrderByFullName();
    List<User> findAllByOrderByFullName();
    List<User> findByRole_RoleNameAndActiveTrueOrderByFullName(String roleName);
    long countByActiveTrue();
}
