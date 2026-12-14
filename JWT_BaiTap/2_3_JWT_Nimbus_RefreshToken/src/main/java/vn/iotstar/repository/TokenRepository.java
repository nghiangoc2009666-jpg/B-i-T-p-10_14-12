package vn.iotstar.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.iotstar.entity.TokenRecord;

@Repository
public interface TokenRepository extends JpaRepository<TokenRecord, Long> {
	Optional<TokenRecord> findByJti(String jti);

	List<TokenRecord> findBySidAndRevokedFalse(String sid);

	List<TokenRecord> findByUserIdAndRevokedFalse(Integer userId);

	long deleteByExpiresAtBefore(Instant time);
}
