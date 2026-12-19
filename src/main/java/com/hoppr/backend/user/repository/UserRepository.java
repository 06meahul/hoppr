package com.hoppr.backend.user.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.hoppr.backend.user.entity.User;


public interface UserRepository extends JpaRepository<User, Long>{
    // used emails as names can be common , emails will be unique(unique = true).
    Optional<User> findByEmail(String email);
    boolean existsbyEmail(String email);
    
} 