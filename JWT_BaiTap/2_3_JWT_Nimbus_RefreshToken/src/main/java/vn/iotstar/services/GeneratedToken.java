package vn.iotstar.services;

import java.time.Instant;

public record GeneratedToken(String token, String jti, String sid, Instant expiresAt) {
}
