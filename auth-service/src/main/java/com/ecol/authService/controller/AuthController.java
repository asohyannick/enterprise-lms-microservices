package com.ecol.authService.controller;
import com.ecol.authService.config.messageResponse.MessageResponse;
import com.ecol.authService.dto.authRequestDto.AuthRequestDto;
import com.ecol.authService.dto.blockAccountRequestDTO.BlockAccountRequestDto;
import com.ecol.authService.dto.forgotPasswordRequestDTO.ForgotPasswordRequestDto;
import com.ecol.authService.dto.loginRequestDTO.LoginRequestDto;
import com.ecol.authService.dto.refreshRequestDto.RefreshRequestDto;
import com.ecol.authService.dto.resendOTPVerificationCode.ResendOTPVerificationCode;
import com.ecol.authService.dto.resendPasswordlessToken.ResendPasswordlessToken;
import com.ecol.authService.dto.resetPasswordRequestDTO.ResetPasswordRequestDto;
import com.ecol.authService.dto.sendPasswordlessLinkDto.SendPasswordlessLinkDto;
import com.ecol.authService.dto.tokenResponse.TokenResponse;
import com.ecol.authService.dto.unBlockAccountRequestDto.UnBlockAccountRequestDto;
import com.ecol.authService.dto.userResponseDto.UserResponseDto;
import com.ecol.authService.dto.verifyFirebaseIdTokenDto.VerifyFirebaseIdTokenDto;
import com.ecol.authService.dto.verifyOtpRequestDto.VerifyOtpRequestDto;
import com.ecol.authService.dto.verifyPasswordlessToken.VerifyPasswordlessToken;
import com.ecol.authService.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/${api.version}/auth")
@RequiredArgsConstructor
@Tag(name = "Auth Service", description = "Registration, OTP verification and authentication endpoints")
public class AuthController {

	private final AuthService authService;

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Register a new account")
	public MessageResponse<Void> register(
			@Valid @RequestBody AuthRequestDto dto
	) {
		return authService.register(dto);
	}

	@PostMapping("/verify-otp")
	@Operation(summary = "Verify email with OTP")
	public MessageResponse<Void> verifyOtp(
			@Valid
			@RequestBody VerifyOtpRequestDto dto
	) {
		return authService.verifyOtp(dto);
	}

	@PostMapping("/resend-otp")
	@Operation(summary = "Resend the verification OTP")
	public MessageResponse<Void> resendOtp(
			@Valid @RequestBody ResendOTPVerificationCode dto
	) {
		return authService.resendOtp(dto);
	}

	@PostMapping("/login")
	@Operation(summary = "Login with email and password")
	public TokenResponse login(
			@Valid @RequestBody LoginRequestDto dto
	) {
		return authService.login(dto);
	}

	@PostMapping("/google-login")
	@Operation(summary = "Login with a Firebase/Google ID token")
	public TokenResponse googleLogin(
			@Valid @RequestBody VerifyFirebaseIdTokenDto dto
	) {
		return authService.googleLogin(dto);
	}

	@PostMapping("/refresh")
	@Operation(summary = "Generate a new access token")
	public TokenResponse refresh(
			@Valid @RequestBody RefreshRequestDto dto
	) {
		return authService.refresh(dto);
	}

	@PostMapping("/logout")
	@Operation(summary = "Logout (revokes the refresh token)")
	public MessageResponse<Void> logout(
			@Valid @RequestBody RefreshRequestDto dto) {
		return authService.logout(dto);
	}

	@PostMapping("/passwordless/send")
	public MessageResponse<Void> sendLink(
			@Valid @RequestBody SendPasswordlessLinkDto dto) {
		return authService.sendMagicLink(dto.email());
	}

	@PostMapping("/passwordless/resend")
	public MessageResponse<Void> resendLink(
			@Valid @RequestBody ResendPasswordlessToken dto
	) {
		return authService.sendMagicLink(dto.email());
	}

	@PostMapping("/passwordless/verify")
	public TokenResponse verifyLink(@Valid @RequestBody VerifyPasswordlessToken dto) {
		return authService.verifyMagicLink(dto);
	}

	@PostMapping("/forgot-password")
	public MessageResponse<Void> forgot(@Valid @RequestBody ForgotPasswordRequestDto dto) {
		return authService.forgotPassword(dto);
	}

	@PostMapping("/reset-password")
	public MessageResponse<Void> reset(
			@RequestParam String token,
			@Valid @RequestBody ResetPasswordRequestDto dto
	) {
		return authService.resetPassword(token, dto);
	}

	// ── admin only ─────────────────────────────────────────
	@GetMapping("/users")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Fetch users")
	@Secured("ADMIN")
	public MessageResponse<PagedModel<UserResponseDto>> users(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return authService.fetchUsers(page, size);
	}

	@GetMapping("/users/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Fetch a user by ID")
	@Secured("ADMIN")
	public MessageResponse<UserResponseDto> user(
			@PathVariable UUID id
	) {
		return authService.fetchUser(id);
	}

	@PatchMapping("/users/{id}/block")
	@PreAuthorize("hasRole('ADMIN')")
	@Secured("ADMIN")
	public MessageResponse<Void> block(
			@PathVariable UUID id,
			@Valid @RequestBody BlockAccountRequestDto dto
	) {
		return authService.blockAccount(id, dto);
	}

	@PatchMapping("/users/{id}/unblock")
	@PreAuthorize("hasRole('ADMIN')")
	@Secured("ADMIN")
	public MessageResponse<Void> unblock(
			@PathVariable UUID id,
			@Valid @RequestBody UnBlockAccountRequestDto dto
	) {
		return authService.unblockAccount(id, dto);
	}

	@DeleteMapping("/users/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Secured("ADMIN")
	public MessageResponse<Void> delete(
			@PathVariable UUID id
	) {
		return authService.deleteUser(id);
	}
}