package com.ecol.authService.entity;
import com.ecol.authService.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(
        name = "users",
        indexes = {
                @Index(name = "idx_user_email", columnList = "email"),
                @Index(name = "idx_user_otp_code", columnList = "otpCode", unique = true)
        }
)
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "first_name", length = 100)
    private String firstName;
    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 256)
    private String email;

    @Column(name = "password")
    private String password;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private UserRole role;

    @Column(nullable = false)
    private boolean accountVerified;
    @Column(nullable = false)
    private boolean accountBlocked;
    @Column(nullable = false)
    private boolean accountDeleted;
    @Column(nullable = false)
    private boolean accountSuspended;
    @Column(nullable = false)
    private boolean accountLocked;

    @Column(length = 100)
    private String otpCode;
    @Column(nullable = false)
    private boolean otpCodeVerified;
    private Instant otpExpiryDate;
    @Column(nullable = false)
    private int otpAttempts;

    private String magicLinkToken;
    private Instant magicLinkExpiryDate;
    private String verifyMagicLinkToken;

    private String forgotPassword;
    private Instant forgotPasswordExpiryDate;
    private String resetPassword;

    @Column(nullable = false)
    private int failedLoginAttempts;
    private Instant lockedUntil;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    private void normalize() {
        if (email != null) email = email.toLowerCase();
    }
}