package com.ecol.authService.repository;
import com.ecol.authService.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
  Optional<User> findByEmail(String email);
  Optional<User> findByMagicLinkToken(String hash);
  Optional<User> findByForgotPassword(String hash);
  Page<User> findByAccountDeletedFalse(Pageable pageable);
  Optional<User> findByOtpCode(String hash);
  boolean existsByOtpCode(String hash);
}