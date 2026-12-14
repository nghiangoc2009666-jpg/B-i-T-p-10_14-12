package vn.iotstar.models;

/** expiresIn / refreshExpiresIn tinh bang GIAY (chuan OAuth2). */
public record AuthResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
		long refreshExpiresIn) {
}
