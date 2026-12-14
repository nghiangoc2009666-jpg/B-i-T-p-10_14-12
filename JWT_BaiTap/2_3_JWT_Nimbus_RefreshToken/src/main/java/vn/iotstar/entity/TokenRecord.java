package vn.iotstar.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Moi access/refresh token phat hanh ra deu duoc luu 1 dong (chi luu jti, KHONG luu chuoi token).
 * - jti      : ma dinh danh duy nhat cua token (claim "jti")
 * - sid      : ma phien dang nhap (claim "sid") - access + refresh cua cung 1 lan login co cung sid
 * - revoked  : da bi thu hoi (logout / revoke / xoay vong refresh token)
 * - rotated  : refresh token da duoc doi lay cap token moi (dung de phat hien tai su dung lai = bi danh cap)
 */
@Entity
@Table(name = "jwt_tokens", indexes = { @Index(name = "idx_jwt_tokens_sid", columnList = "sid"),
		@Index(name = "idx_jwt_tokens_user", columnList = "user_id") })
@Getter
@Setter
@NoArgsConstructor
public class TokenRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 64)
	private String jti;

	@Column(nullable = false, length = 64)
	private String sid;

	@Column(name = "user_id", nullable = false)
	private Integer userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "token_type", nullable = false, length = 10)
	private TokenType type;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(nullable = false)
	private boolean revoked;

	@Column(nullable = false)
	private boolean rotated;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();
}
