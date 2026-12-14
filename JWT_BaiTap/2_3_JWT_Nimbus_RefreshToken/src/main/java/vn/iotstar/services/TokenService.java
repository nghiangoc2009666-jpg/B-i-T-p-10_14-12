package vn.iotstar.services;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nimbusds.jwt.JWTClaimsSet;

import vn.iotstar.entity.TokenRecord;
import vn.iotstar.entity.TokenType;
import vn.iotstar.entity.User;
import vn.iotstar.exceptions.InvalidTokenException;
import vn.iotstar.exceptions.TokenExpiredException;
import vn.iotstar.models.AuthResponse;
import vn.iotstar.repository.TokenRepository;
import vn.iotstar.repository.UserRepository;

/**
 * Quan ly vong doi token trong DB (mo hinh "whitelist"): token chi hop le khi
 * chu ky dung + chua het han + con dong active trong bang jwt_tokens.
 */
@Service
public class TokenService {
	private final JwtService jwtService;
	private final TokenRepository tokenRepository;
	private final UserRepository userRepository;

	public TokenService(JwtService jwtService, TokenRepository tokenRepository, UserRepository userRepository) {
		this.jwtService = jwtService;
		this.tokenRepository = tokenRepository;
		this.userRepository = userRepository;
	}

	/** Dang nhap moi -> tao phien (sid) moi + cap access/refresh token. */
	@Transactional
	public AuthResponse issueNewSession(User user) {
		return issuePair(user, UUID.randomUUID().toString());
	}

	/**
	 * Doi refresh token lay cap token moi (refresh token rotation).
	 * - Refresh token cu bi vo hieu hoa (rotated).
	 * - Neu mot refresh token DA XOAY VONG bi dung lai -> nghi bi danh cap -> thu hoi TOAN BO token cua user.
	 * noRollbackFor: de viec thu hoi van duoc commit du sau do nem exception 401.
	 */
	@Transactional(noRollbackFor = InvalidTokenException.class)
	public AuthResponse refresh(String refreshToken) {
		JWTClaimsSet claims = jwtService.parseAndValidate(refreshToken, TokenType.REFRESH);

		TokenRecord record = tokenRepository.findByJti(claims.getJWTID())
				.orElseThrow(() -> new InvalidTokenException("Refresh token is not recognised"));

		if (record.isRevoked()) {
			if (record.isRotated()) {
				revokeAllForUser(record.getUserId());
				throw new InvalidTokenException(
						"Refresh token reuse detected - all sessions of this user have been revoked");
			}
			throw new InvalidTokenException("Refresh token has been revoked");
		}

		User user = userRepository.findById(record.getUserId())
				.orElseThrow(() -> new InvalidTokenException("User no longer exists"));
		if (!user.isEnabled()) {
			throw new InvalidTokenException("Account is disabled");
		}

		String sid = record.getSid();
		// vo hieu hoa access token cu + refresh token cu cua phien nay
		for (TokenRecord t : tokenRepository.findBySidAndRevokedFalse(sid)) {
			markRevoked(t, t.getType() == TokenType.REFRESH);
		}
		return issuePair(user, sid);
	}

	/** Token con hieu luc? (co trong DB, chua revoke, chua het han) - filter goi o moi request. */
	@Transactional(readOnly = true)
	public boolean isActive(String jti) {
		return tokenRepository.findByJti(jti)
				.map(t -> !t.isRevoked() && t.getExpiresAt().isAfter(Instant.now()))
				.orElse(false);
	}

	/** Dang xuat 1 phien: thu hoi access + refresh cua sid. */
	@Transactional
	public void revokeSession(String sid) {
		for (TokenRecord t : tokenRepository.findBySidAndRevokedFalse(sid)) {
			markRevoked(t, false);
		}
	}

	/** Dang xuat moi thiet bi cua user. */
	@Transactional
	public void revokeAllForUser(Integer userId) {
		for (TokenRecord t : tokenRepository.findByUserIdAndRevokedFalse(userId)) {
			markRevoked(t, false);
		}
	}

	/**
	 * Thu hoi mot token cu the (chi token cua chinh user).
	 * - access token  -> chi thu hoi token do
	 * - refresh token -> thu hoi ca phien (sid)
	 * Token da het han thi coi nhu da vo hieu, khong lam gi.
	 */
	@Transactional
	public void revokeToken(String token, User owner) {
		JWTClaimsSet claims;
		try {
			claims = jwtService.parseAndValidate(token, null);
		} catch (TokenExpiredException e) {
			return;
		}
		if (!owner.getUsername().equals(claims.getSubject())) {
			throw new AccessDeniedException("This token does not belong to you");
		}
		if (JwtService.tokenType(claims) == TokenType.REFRESH) {
			revokeSession(JwtService.sessionId(claims));
		} else {
			tokenRepository.findByJti(claims.getJWTID()).ifPresent(t -> markRevoked(t, false));
		}
	}

	/** Xoa dong token da het han tu hon 1 ngay (goi boi TokenCleanupJob). */
	@Transactional
	public long purgeExpired() {
		return tokenRepository.deleteByExpiresAtBefore(Instant.now().minus(1, ChronoUnit.DAYS));
	}

	// ------------------------------------------------------------------

	private AuthResponse issuePair(User user, String sid) {
		GeneratedToken access = jwtService.generate(user, TokenType.ACCESS, sid);
		GeneratedToken refresh = jwtService.generate(user, TokenType.REFRESH, sid);
		tokenRepository.save(toRecord(access, user.getId(), TokenType.ACCESS));
		tokenRepository.save(toRecord(refresh, user.getId(), TokenType.REFRESH));
		return new AuthResponse(access.token(), refresh.token(), "Bearer",
				jwtService.getAccessExpirationMs() / 1000, jwtService.getRefreshExpirationMs() / 1000);
	}

	private TokenRecord toRecord(GeneratedToken g, Integer userId, TokenType type) {
		TokenRecord r = new TokenRecord();
		r.setJti(g.jti());
		r.setSid(g.sid());
		r.setUserId(userId);
		r.setType(type);
		r.setExpiresAt(g.expiresAt());
		return r;
	}

	private void markRevoked(TokenRecord t, boolean rotated) {
		t.setRevoked(true);
		t.setRotated(rotated);
		t.setRevokedAt(Instant.now());
	}
}
