package com.ecol.authService.service;
import com.ecol.authService.config.kafkaConfig.AuthEventProducer;
import com.ecol.authService.config.messageResponse.MessageResponse;
import com.ecol.authService.config.securityConfig.firebaseTokenVerifier.FirebaseTokenVerifier;
import com.ecol.authService.config.securityConfig.keycloakClient.KeycloakClient;
import com.ecol.authService.dto.authRequestDto.AuthRequestDto;
import com.ecol.authService.dto.blockAccountRequestDTO.BlockAccountRequestDto;
import com.ecol.authService.dto.forgotPasswordRequestDTO.ForgotPasswordRequestDto;
import com.ecol.authService.dto.loginRequestDTO.LoginRequestDto;
import com.ecol.authService.dto.refreshRequestDto.RefreshRequestDto;
import com.ecol.authService.dto.resendOTPVerificationCode.ResendOTPVerificationCode;
import com.ecol.authService.dto.resetPasswordRequestDTO.ResetPasswordRequestDto;
import com.ecol.authService.dto.tokenResponse.TokenResponse;
import com.ecol.authService.dto.unBlockAccountRequestDto.UnBlockAccountRequestDto;
import com.ecol.authService.dto.userRegisteredEvent.UserRegisteredEvent;
import com.ecol.authService.dto.userResponseDto.UserResponseDto;
import com.ecol.authService.dto.verifyFirebaseIdTokenDto.VerifyFirebaseIdTokenDto;
import com.ecol.authService.dto.verifyOtpRequestDto.VerifyOtpRequestDto;
import com.ecol.authService.dto.verifyPasswordlessToken.VerifyPasswordlessToken;
import com.ecol.authService.entity.User;
import com.ecol.authService.enums.AuthEventType;
import com.ecol.authService.enums.UserRole;
import com.ecol.authService.exception.apiException.ApiException;
import com.ecol.authService.mapper.UserMapper;
import com.ecol.authService.repository.UserRepository;
import com.ecol.authService.utils.tokenUtil.TokenUtil;
import com.ecol.authService.utils.tokenUtil.otpHasher.OtpHasher;
import com.google.firebase.auth.FirebaseToken;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;
	private final KeycloakClient keycloak;
	private final FirebaseTokenVerifier firebase;
	private final AuthEventProducer authEventProducer;
	private final OtpHasher otpHasher;

	private static final long OTP_EXPIRY_MINUTES = 5;
	private static final long OTP_RESEND_COOLDOWN_SECONDS = 60;
	private static final int  MAX_OTP_ATTEMPTS = 5;
	private static final long MAGIC_LINK_EXPIRY_MINUTES = 15;
	private static final long RESET_EXPIRY_MINUTES = 15;
	private static final int  MAX_FAILED_ATTEMPTS = 5;
	private static final long LOCK_DURATION_MINUTES = 30;
	private static final UserRole DEFAULT_ROLE = UserRole.STUDENT;

	private final SecureRandom random = new SecureRandom();

	// ── register ───────────────────────────────────────────
	public MessageResponse<Void> register(AuthRequestDto dto) {
		String email = dto.email().toLowerCase();
		if (userRepository.findByEmail(email).isPresent())
			throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");

		String keycloakId;
		try {
			keycloakId = keycloak.createUser(email, dto.password(), dto.firstName(), dto.lastName(), false);
		} catch (HttpClientErrorException.Conflict e) {
			throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
		}

		User user;
		String code;
		try {
			keycloak.assignRealmRole(keycloakId, DEFAULT_ROLE.name());
			user = userMapper.toEntity(dto);
			user.setId(UUID.fromString(keycloakId));
			user.setEmail(email);
			user.setRole(DEFAULT_ROLE);
			code = issueOtp(user);
			user = userRepository.save(user);
		} catch (RuntimeException e) {                       // compensate: no orphan Keycloak users
			log.error("Registration failed after Keycloak user creation, rolling back {}", keycloakId, e);
			keycloak.deleteUser(keycloakId);
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Registration failed, please try again");
		}

		authEventProducer.publishUserRegistered(new UserRegisteredEvent(
				user.getId().toString(), email, user.getFirstName(), user.getLastName(), user.getRole(), Instant.now()));
		notify(AuthEventType.OTP_REQUESTED, user, Map.of("otpCode", code, "expiresInMinutes", String.valueOf(OTP_EXPIRY_MINUTES)));
		return MessageResponse.created("Registered. Enter the code sent to your email to activate your account.");
	}

	// ── verify / resend OTP ────────────────────────────────
	public MessageResponse<Void> verifyOtp(VerifyOtpRequestDto dto) {
		User user = userRepository.findByOtpCode(otpHasher.hash(dto.otpCode()))
				.filter(u -> !u.isAccountDeleted())
				.orElseThrow(this::badCode);
		if (user.isAccountVerified()) throw new ApiException(HttpStatus.CONFLICT, "Account already verified");
		if (user.getOtpExpiryDate() == null || user.getOtpExpiryDate().isBefore(Instant.now()))
			throw badCode();

		user.setAccountVerified(true);
		user.setOtpCodeVerified(true);
		user.setOtpCode(null);
		user.setOtpExpiryDate(null);
		user.setOtpAttempts(0);
		keycloak.updateUser(user.getId().toString(), Map.of(
				"enabled",
				keycloakEnabled(user),
				"emailVerified", true
		));
		userRepository.save(user);

		notify(AuthEventType.EMAIL_VERIFIED, user, Map.of());
		return MessageResponse.ok("Account verified. You can now log in.");
	}

	public MessageResponse<Void> resendOtp(ResendOTPVerificationCode dto) {
		activeUser(dto.email()).filter(u -> !u.isAccountVerified()).ifPresent(u -> {
			String code = issueOtp(u);
			userRepository.save(u);
			notify(AuthEventType.OTP_REQUESTED, u, Map.of("otpCode", code, "expiresInMinutes", String.valueOf(OTP_EXPIRY_MINUTES)));
		});
		return MessageResponse.ok("If the account needs verification, a new code has been sent.");
	}

	// ── login / refresh / logout ───────────────────────────
	public TokenResponse login(LoginRequestDto dto) {
		User user = activeUser(dto.email())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
		assertCanAuthenticate(user);

		TokenResponse tokens;
		try {
			tokens = keycloak.passwordGrant(user.getEmail(), dto.password());
		} catch (HttpClientErrorException e) {
			registerFailedAttempt(user);
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
		}
		if (user.getFailedLoginAttempts() > 0) {
			user.setFailedLoginAttempts(0);
			userRepository.save(user);
		}
		return tokens;
	}

	public TokenResponse refresh(RefreshRequestDto dto) {
		try {
			return keycloak.refreshGrant(dto.refreshToken());
		} catch (HttpClientErrorException e) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired");
		}
	}

	public MessageResponse<Void> logout(RefreshRequestDto dto) {
		try { keycloak.logout(dto.refreshToken()); }
		catch (HttpClientErrorException e) { log.debug("Logout with stale token ignored"); }
		return MessageResponse.ok("Logged out");
	}

	// ── google (Firebase) login ────────────────────────────
	public TokenResponse googleLogin(VerifyFirebaseIdTokenDto dto) {
		FirebaseToken fb = firebase.verify(dto.idToken());
		if (fb.getEmail() == null || !fb.isEmailVerified())
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Google account email is not verified");
		String email = fb.getEmail().toLowerCase();

		User user = userRepository.findByEmail(email).orElseGet(() -> createSocialUser(email, fb.getName()));
		if (user.isAccountDeleted()) throw new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in failed");

		if (!user.isAccountVerified()) {
			user.setAccountVerified(true);
			keycloak.updateUser(user.getId().toString(), Map.of("enabled", keycloakEnabled(user), "emailVerified", true));
			userRepository.save(user);
		}
		assertCanAuthenticate(user);
		return keycloak.impersonate(user.getId().toString());
	}

	private User createSocialUser(String email, String displayName) {
		String[] parts = (displayName == null ? "" : displayName.trim()).split(" ", 2);
		String first = parts[0].isBlank() ? email.substring(0, email.indexOf('@')) : parts[0];
		String last = parts.length > 1 ? parts[1] : "";

		String id = keycloak.createUser(email, UUID.randomUUID().toString(), first, last, true);
		try {
			keycloak.assignRealmRole(id, DEFAULT_ROLE.name());
			User u = new User();
			u.setId(UUID.fromString(id));
			u.setEmail(email);
			u.setFirstName(first);
			u.setLastName(last);
			u.setRole(DEFAULT_ROLE);
			u.setAccountVerified(true);
			u = userRepository.save(u);
			authEventProducer.publishUserRegistered(new UserRegisteredEvent(
					id, email, first, last, DEFAULT_ROLE, Instant.now()));
			return u;
		} catch (RuntimeException e) {
			keycloak.deleteUser(id);
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Sign-in failed, please try again");
		}
	}

	// ── passwordless (magic link) ──────────────────────────
	public MessageResponse<Void> sendMagicLink(String email) {
		activeUser(email).filter(User::isAccountVerified).ifPresent(u -> {
			String raw = TokenUtil.randomToken();
			u.setMagicLinkToken(TokenUtil.sha256(raw));
			u.setMagicLinkExpiryDate(Instant.now().plus(MAGIC_LINK_EXPIRY_MINUTES, ChronoUnit.MINUTES));
			userRepository.save(u);
			notify(AuthEventType.MAGIC_LINK_REQUESTED, u,
					Map.of("token", raw, "expiresInMinutes", String.valueOf(MAGIC_LINK_EXPIRY_MINUTES)));
		});
		return MessageResponse.ok("If the email exists, a sign-in link has been sent.");
	}

	public TokenResponse verifyMagicLink(VerifyPasswordlessToken dto) {
		User user = userRepository.findByMagicLinkToken(TokenUtil.sha256(dto.verifyMagicLinkToken()))
				.filter(u -> !u.isAccountDeleted())
				.filter(u -> u.getMagicLinkExpiryDate() != null && u.getMagicLinkExpiryDate().isAfter(Instant.now()))
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Link is invalid or expired"));
		assertCanAuthenticate(user);
		user.setMagicLinkToken(null);                              // single use
		user.setMagicLinkExpiryDate(null);
		userRepository.save(user);
		return keycloak.impersonate(user.getId().toString());
	}

	// ── forgot / reset password ────────────────────────────
	public MessageResponse<Void> forgotPassword(ForgotPasswordRequestDto dto) {
		activeUser(dto.email()).filter(User::isAccountVerified).ifPresent(u -> {
			String raw = TokenUtil.randomToken();
			u.setForgotPassword(TokenUtil.sha256(raw));
			u.setForgotPasswordExpiryDate(Instant.now().plus(RESET_EXPIRY_MINUTES, ChronoUnit.MINUTES));
			userRepository.save(u);
			notify(AuthEventType.PASSWORD_RESET_REQUESTED, u,
					Map.of("token", raw, "expiresInMinutes", String.valueOf(RESET_EXPIRY_MINUTES)));
		});
		return MessageResponse.ok("If the email exists, a reset link has been sent.");   // no user enumeration
	}

	public MessageResponse<Void> resetPassword(String token, ResetPasswordRequestDto dto) {
		if (!dto.newPassword().equals(dto.confirmPassword()))
			throw new ApiException(HttpStatus.BAD_REQUEST, "Passwords do not match");

		User user = userRepository.findByForgotPassword(TokenUtil.sha256(token))
				.filter(u -> !u.isAccountDeleted())
				.filter(u -> u.getForgotPasswordExpiryDate() != null && u.getForgotPasswordExpiryDate().isAfter(Instant.now()))
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Reset link is invalid or expired"));

		String id = user.getId().toString();
		keycloak.resetPassword(id, dto.newPassword());
		keycloak.logoutAllSessions(id);

		user.setForgotPassword(null);
		user.setForgotPasswordExpiryDate(null);
		user.setFailedLoginAttempts(0);
		user.setAccountLocked(false);
		user.setLockedUntil(null);
		userRepository.save(user);

		notify(AuthEventType.PASSWORD_CHANGED, user, Map.of());
		return MessageResponse.ok("Password updated. Please log in.");
	}

	// ── admin operations ───────────────────────────────────
	public MessageResponse<Void> blockAccount(UUID id, BlockAccountRequestDto dto) {
		User user = requireById(id);
		user.setAccountBlocked(true);
		keycloak.updateUser(id.toString(), Map.of("enabled", false));
		keycloak.logoutAllSessions(id.toString());
		userRepository.save(user);
		notify(AuthEventType.ACCOUNT_BLOCKED, user, Map.of("reason", dto.reason()));
		return MessageResponse.ok("Account blocked");
	}

	public MessageResponse<Void> unblockAccount(UUID id, UnBlockAccountRequestDto dto) {
		User user = requireById(id);
		user.setAccountBlocked(false);
		user.setAccountLocked(false);
		user.setLockedUntil(null);
		user.setFailedLoginAttempts(0);
		keycloak.updateUser(id.toString(), Map.of("enabled", keycloakEnabled(user)));
		userRepository.save(user);
		notify(AuthEventType.ACCOUNT_UNBLOCKED, user, Map.of("reason", dto.reason()));
		return MessageResponse.ok("Account unblocked");
	}

	public MessageResponse<Void> deleteUser(UUID id) {                    // soft delete
		User user = requireById(id);
		user.setAccountDeleted(true);
		keycloak.updateUser(id.toString(), Map.of("enabled", false));
		keycloak.logoutAllSessions(id.toString());
		userRepository.save(user);
		notify(AuthEventType.ACCOUNT_DELETED, user, Map.of());
		return MessageResponse.ok("User deleted");
	}

	public MessageResponse<PagedModel<UserResponseDto>> fetchUsers(int page, int size) {
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
				Sort.by("createdAt").descending());
		return MessageResponse.ok("Users fetched",
				new PagedModel<>(userRepository.findByAccountDeletedFalse(pageable).map(userMapper::toResponseDto)));
	}

	public MessageResponse<UserResponseDto> fetchUser(UUID id) {
		return MessageResponse.ok("User fetched", userMapper.toResponseDto(requireById(id)));
	}

	// ── helpers ────────────────────────────────────────────
	private Optional<User> activeUser(String email) {
		return userRepository.findByEmail(email.toLowerCase()).filter(u -> !u.isAccountDeleted());
	}

	private User requireById(UUID id) {
		return userRepository.findById(id).filter(u -> !u.isAccountDeleted())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
	}

	private ApiException badCode() {
		return new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired code");
	}

	private boolean keycloakEnabled(User u) {
		return u.isAccountVerified() && !u.isAccountBlocked() && !u.isAccountSuspended() && !u.isAccountDeleted();
	}

	private String issueOtp(User u) {
		if (u.getOtpExpiryDate() != null && u.getOtpExpiryDate()
				.minus(OTP_EXPIRY_MINUTES, ChronoUnit.MINUTES)
				.plusSeconds(OTP_RESEND_COOLDOWN_SECONDS)
				.isAfter(Instant.now()))
			throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Please wait before requesting another code");
		String code = "%06d".formatted(random.nextInt(1_000_000));
		u.setOtpCode(passwordEncoder.encode(code));
		u.setOtpExpiryDate(Instant.now().plus(OTP_EXPIRY_MINUTES, ChronoUnit.MINUTES));
		u.setOtpCodeVerified(false);
		u.setOtpAttempts(0);
		return code;
	}

	private void assertCanAuthenticate(User u) {
		if (u.isAccountDeleted())
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
		if (!u.isAccountVerified())
			throw new ApiException(HttpStatus.FORBIDDEN, "Please verify your email first");
		if (u.isAccountBlocked())
			throw new ApiException(HttpStatus.FORBIDDEN, "This account has been blocked");
		if (u.isAccountSuspended())
			throw new ApiException(HttpStatus.FORBIDDEN, "This account has been suspended");
		if (u.isAccountLocked()) {
			if (u.getLockedUntil() != null && u.getLockedUntil().isAfter(Instant.now()))
				throw new ApiException(HttpStatus.LOCKED, "Account temporarily locked. Try again later");
			u.setAccountLocked(false);
			u.setLockedUntil(null);
			u.setFailedLoginAttempts(0);
			userRepository.save(u);
		}
	}

	private void registerFailedAttempt(User u) {
		u.setFailedLoginAttempts(u.getFailedLoginAttempts() + 1);
		if (u.getFailedLoginAttempts() >= MAX_FAILED_ATTEMPTS) {
			u.setAccountLocked(true);
			u.setLockedUntil(Instant.now().plus(LOCK_DURATION_MINUTES, ChronoUnit.MINUTES));
			userRepository.save(u);
			authEventProducer.publishAccountLocked(u.getId().toString(), u.getEmail(), "Too many failed login attempts");
			return;
		}
		userRepository.save(u);
	}

	private void notify(AuthEventType type, User u, Map<String, String> data) {
		authEventProducer.publishNotification(type, u.getId().toString(), u.getEmail(), u.getFirstName(), data);
	}
}