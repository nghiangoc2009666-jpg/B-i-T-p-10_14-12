package vn.iotstar.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TokenCleanupJob {
	private static final Logger log = LoggerFactory.getLogger(TokenCleanupJob.class);
	private final TokenService tokenService;

	public TokenCleanupJob(TokenService tokenService) {
		this.tokenService = tokenService;
	}

	/** Moi gio don 1 lan. */
	@Scheduled(cron = "0 0 * * * *")
	public void purgeExpiredTokens() {
		long n = tokenService.purgeExpired();
		if (n > 0) {
			log.info("Purged {} expired token records", n);
		}
	}
}
