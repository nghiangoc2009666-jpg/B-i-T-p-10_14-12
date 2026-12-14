package vn.iotstar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // de chay TokenCleanupJob (don token het han trong DB)
public class JwtNimbusApplication {
	public static void main(String[] args) {
		SpringApplication.run(JwtNimbusApplication.class, args);
	}
}
