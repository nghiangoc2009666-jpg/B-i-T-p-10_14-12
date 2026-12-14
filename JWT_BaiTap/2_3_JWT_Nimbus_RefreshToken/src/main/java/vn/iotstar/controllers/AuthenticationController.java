package vn.iotstar.controllers;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nimbusds.jwt.JWTClaimsSet;

import vn.iotstar.entity.User;
import vn.iotstar.filter.JwtAuthenticationFilter;
import vn.iotstar.models.AuthResponse;
import vn.iotstar.models.LoginUserModel;
import vn.iotstar.models.RefreshRequest;
import vn.iotstar.models.RegisterUserModel;
import vn.iotstar.models.RevokeRequest;
import vn.iotstar.services.AuthenticationService;
import vn.iotstar.services.JwtService;
import vn.iotstar.services.TokenService;

@RequestMapping("/auth")
@RestController
public class AuthenticationController {
	private final AuthenticationService authenticationService;
	private final TokenService tokenService;

	public AuthenticationController(AuthenticationService authenticationService, TokenService tokenService) {
		this.authenticationService = authenticationService;
		this.tokenService = tokenService;
	}

	@PostMapping("/signup")
	public ResponseEntity<User> register(@RequestBody RegisterUserModel registerUser) {
		return ResponseEntity.ok(authenticationService.signup(registerUser));
	}

	/** Dang nhap -> access token + refresh token */
	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@RequestBody LoginUserModel loginUser) {
		User user = authenticationService.authenticate(loginUser);
		return ResponseEntity.ok(tokenService.issueNewSession(user));
	}

	/** Doi refresh token lay cap token moi (rotation). Khong can Authorization header. */
	@PostMapping("/refresh")
	public ResponseEntity<AuthResponse> refresh(@RequestBody RefreshRequest request) {
		return ResponseEntity.ok(tokenService.refresh(request.refreshToken()));
	}

	/** Dang xuat phien hien tai: thu hoi access token dang dung + refresh token cung phien. */
	@PostMapping("/logout")
	public ResponseEntity<Map<String, String>> logout(
			@RequestAttribute(JwtAuthenticationFilter.CLAIMS_ATTRIBUTE) JWTClaimsSet claims) {
		tokenService.revokeSession(JwtService.sessionId(claims));
		return ResponseEntity.ok(Map.of("message", "Logged out"));
	}

	/** Dang xuat tat ca thiet bi cua user. */
	@PostMapping("/logout-all")
	public ResponseEntity<Map<String, String>> logoutAll(@AuthenticationPrincipal User user) {
		tokenService.revokeAllForUser(user.getId());
		return ResponseEntity.ok(Map.of("message", "All sessions revoked"));
	}

	/** Thu hoi mot token bat ky cua chinh minh (access hoac refresh). */
	@PostMapping("/revoke")
	public ResponseEntity<Map<String, String>> revoke(@RequestBody RevokeRequest request,
			@AuthenticationPrincipal User user) {
		tokenService.revokeToken(request.token(), user);
		return ResponseEntity.ok(Map.of("message", "Token revoked"));
	}
}
