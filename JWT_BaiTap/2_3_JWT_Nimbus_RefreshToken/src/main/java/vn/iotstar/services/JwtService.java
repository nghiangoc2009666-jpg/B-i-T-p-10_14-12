package vn.iotstar.services;

import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import vn.iotstar.entity.TokenType;
import vn.iotstar.exceptions.InvalidTokenException;
import vn.iotstar.exceptions.TokenExpiredException;

/**
 * Tao / kiem tra JWT bang thu vien Nimbus JOSE + JWT (HS256).
 * Chi lo phan MAT MA (ky, xac thuc chu ky, han dung, issuer, loai token).
 * Viec token co bi thu hoi hay khong do TokenService (DB) kiem tra.
 */
@Service
public class JwtService {

	public static final String CLAIM_TOKEN_TYPE = "token_type";
	public static final String CLAIM_SESSION_ID = "sid";
	public static final String CLAIM_ROLES = "roles";

	private final byte[] secret;
	private final String issuer;
	private final long accessExpirationMs;
	private final long refreshExpirationMs;

	public JwtService(@Value("${security.jwt.secret-key}") String secretKey,
			@Value("${security.jwt.issuer}") String issuer,
			@Value("${security.jwt.access-expiration-ms}") long accessExpirationMs,
			@Value("${security.jwt.refresh-expiration-ms}") long refreshExpirationMs) {
		this.secret = Base64.getDecoder().decode(secretKey);
		if (this.secret.length < 32) {
			throw new IllegalStateException("security.jwt.secret-key phai >= 256 bit (32 byte) cho HS256");
		}
		this.issuer = issuer;
		this.accessExpirationMs = accessExpirationMs;
		this.refreshExpirationMs = refreshExpirationMs;
	}

	public long getAccessExpirationMs() {
		return accessExpirationMs;
	}

	public long getRefreshExpirationMs() {
		return refreshExpirationMs;
	}

	/** Phat hanh 1 token (access hoac refresh) thuoc phien {@code sid}. */
	public GeneratedToken generate(UserDetails user, TokenType type, String sid) {
		Instant now = Instant.now();
		Instant exp = now.plusMillis(type == TokenType.ACCESS ? accessExpirationMs : refreshExpirationMs);
		String jti = UUID.randomUUID().toString();

		JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
				.issuer(issuer)
				.subject(user.getUsername())
				.issueTime(Date.from(now))
				.expirationTime(Date.from(exp))
				.jwtID(jti)
				.claim(CLAIM_TOKEN_TYPE, type.name().toLowerCase())
				.claim(CLAIM_SESSION_ID, sid);
		if (type == TokenType.ACCESS) {
			claims.claim(CLAIM_ROLES,
					user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
		}

		try {
			JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build();
			SignedJWT jwt = new SignedJWT(header, claims.build());
			jwt.sign(new MACSigner(secret));
			return new GeneratedToken(jwt.serialize(), jti, sid, exp);
		} catch (JOSEException e) {
			throw new IllegalStateException("Cannot sign JWT", e);
		}
	}

	/**
	 * Kiem tra: dinh dang, thuat toan HS256, chu ky, issuer, han dung, loai token.
	 * 
	 * @param expected loai token mong doi; null = khong kiem tra loai
	 * @throws TokenExpiredException token het han
	 * @throws InvalidTokenException cac loi con lai
	 */
	public JWTClaimsSet parseAndValidate(String token, TokenType expected) {
		if (token == null || token.isBlank()) {
			throw new InvalidTokenException("Token is empty");
		}
		SignedJWT jwt;
		try {
			jwt = SignedJWT.parse(token);
		} catch (ParseException e) {
			throw new InvalidTokenException("Malformed token");
		}

		try {
			if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())) {
				throw new InvalidTokenException("Unsupported signing algorithm");
			}
			if (!jwt.verify(new MACVerifier(secret))) {
				throw new InvalidTokenException("Invalid token signature");
			}
		} catch (JOSEException e) {
			throw new InvalidTokenException("Cannot verify token signature");
		}

		JWTClaimsSet claims;
		try {
			claims = jwt.getJWTClaimsSet();
		} catch (ParseException e) {
			throw new InvalidTokenException("Malformed token claims");
		}

		if (!issuer.equals(claims.getIssuer())) {
			throw new InvalidTokenException("Invalid token issuer");
		}
		Date exp = claims.getExpirationTime();
		if (exp == null) {
			throw new InvalidTokenException("Token has no expiration");
		}
		if (exp.before(new Date())) {
			throw new TokenExpiredException("Token has expired");
		}
		if (claims.getJWTID() == null || claims.getClaim(CLAIM_SESSION_ID) == null) {
			throw new InvalidTokenException("Token is missing jti/sid");
		}
		if (expected != null && !expected.name().toLowerCase().equals(claims.getClaim(CLAIM_TOKEN_TYPE))) {
			throw new InvalidTokenException("Wrong token type, expected " + expected.name().toLowerCase());
		}
		return claims;
	}

	public static String sessionId(JWTClaimsSet claims) {
		return (String) claims.getClaim(CLAIM_SESSION_ID);
	}

	public static TokenType tokenType(JWTClaimsSet claims) {
		return TokenType.valueOf(((String) claims.getClaim(CLAIM_TOKEN_TYPE)).toUpperCase());
	}
}
