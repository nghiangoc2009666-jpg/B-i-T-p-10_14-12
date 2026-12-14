package vn.iotstar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.ObjectMapper;

/** Chay bang H2 (profile "h2") nen khong can MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AuthFlowTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	ObjectMapper om;

	private String json(Object o) throws Exception {
		return om.writeValueAsString(o);
	}

	private String signupAndLogin(String email) throws Exception {
		mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
				.content(json(Map.of("email", email, "password", "123456", "fullName", "Nguyen Huu Trung"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.password").doesNotExist()); // khong lo hash mat khau

		MvcResult r = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(Map.of("email", email, "password", "123456"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiresIn").value(3600000))
				.andReturn();
		return om.readTree(r.getResponse().getContentAsString()).get("token").asText();
	}

	private String uniqueEmail() {
		return UUID.randomUUID() + "@test.vn";
	}

	@Test
	void signupLogin_thenAccessProtectedEndpointWithToken() throws Exception {
		String email = uniqueEmail();
		String token = signupAndLogin(email);

		mvc.perform(get("/users/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email));
		mvc.perform(get("/users/").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void noToken_isForbidden() throws Exception {
		mvc.perform(get("/users/me")).andExpect(status().isForbidden()); // 403 nhu slide 29
	}

	@Test
	void garbageToken_returns401() throws Exception {
		mvc.perform(get("/users/me").header("Authorization", "Bearer dfdfdfdfd"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void tamperedSignature_returns401() throws Exception {
		String token = signupAndLogin(uniqueEmail());
		String[] p = token.split("\\.");
		char first = p[2].charAt(0);
		String bad = p[0] + "." + p[1] + "." + (first == 'A' ? 'B' : 'A') + p[2].substring(1);
		mvc.perform(get("/users/me").header("Authorization", "Bearer " + bad))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void wrongPassword_returns401() throws Exception {
		String email = uniqueEmail();
		signupAndLogin(email);
		mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(Map.of("email", email, "password", "sai-mat-khau"))))
				.andExpect(status().isUnauthorized());
	}
}
