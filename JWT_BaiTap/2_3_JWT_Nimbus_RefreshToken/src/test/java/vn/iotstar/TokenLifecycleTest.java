package vn.iotstar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Kiem thu toan bo vong doi token. Chay bang H2 (profile "h2") nen khong can MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class TokenLifecycleTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	ObjectMapper om;

	// ---------------- helpers ----------------

	private JsonNode postJson(String url, Object body, String bearer, int expectedStatus) throws Exception {
		MockHttpServletRequestBuilder rb = post(url).contentType(MediaType.APPLICATION_JSON)
				.content(om.writeValueAsString(body));
		if (bearer != null) {
			rb.header("Authorization", "Bearer " + bearer);
		}
		String res = mvc.perform(rb).andExpect(status().is(expectedStatus)).andReturn().getResponse()
				.getContentAsString();
		return res.isBlank() ? null : om.readTree(res);
	}

	private int getStatus(String url, String bearer) throws Exception {
		MockHttpServletRequestBuilder rb = get(url);
		if (bearer != null) {
			rb.header("Authorization", "Bearer " + bearer);
		}
		return mvc.perform(rb).andReturn().getResponse().getStatus();
	}

	private String newEmail() {
		return UUID.randomUUID() + "@test.vn";
	}

	private void signup(String email) throws Exception {
		postJson("/auth/signup", Map.of("email", email, "password", "123456", "fullName", "Nguyen Huu Trung"), null, 200);
	}

	private JsonNode login(String email) throws Exception {
		return postJson("/auth/login", Map.of("email", email, "password", "123456"), null, 200);
	}

	// ---------------- tests ----------------

	@Test
	void login_returnsAccessAndRefreshToken() throws Exception {
		String email = newEmail();
		signup(email);
		JsonNode t = login(email);

		org.junit.jupiter.api.Assertions.assertFalse(t.get("accessToken").asText().isBlank());
		org.junit.jupiter.api.Assertions.assertFalse(t.get("refreshToken").asText().isBlank());
		org.junit.jupiter.api.Assertions.assertEquals("Bearer", t.get("tokenType").asText());
		org.junit.jupiter.api.Assertions.assertEquals(900, t.get("expiresIn").asLong());
	}

	@Test
	void protectedEndpoint_needsValidAccessToken() throws Exception {
		String email = newEmail();
		signup(email);
		String at = login(email).get("accessToken").asText();

		org.junit.jupiter.api.Assertions.assertEquals(200, getStatus("/users/me", at));
		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", null));
		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", "dfdfdfdf"));
	}

	@Test
	void tamperedSignature_isRejected() throws Exception {
		String email = newEmail();
		signup(email);
		String at = login(email).get("accessToken").asText();
		String[] p = at.split("\\.");
		String bad = p[0] + "." + p[1] + "." + (p[2].charAt(0) == 'A' ? 'B' : 'A') + p[2].substring(1);

		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", bad));
	}

	@Test
	void refreshTokenCannotBeUsedAsAccessToken() throws Exception {
		String email = newEmail();
		signup(email);
		String rt = login(email).get("refreshToken").asText();

		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", rt));
	}

	@Test
	void accessTokenCannotBeUsedToRefresh() throws Exception {
		String email = newEmail();
		signup(email);
		String at = login(email).get("accessToken").asText();

		postJson("/auth/refresh", Map.of("refreshToken", at), null, 401);
	}

	@Test
	void refresh_rotatesTokens_andDetectsReuse() throws Exception {
		String email = newEmail();
		signup(email);
		JsonNode first = login(email);
		String at1 = first.get("accessToken").asText();
		String rt1 = first.get("refreshToken").asText();

		// 1) doi refresh token -> cap token moi
		JsonNode second = postJson("/auth/refresh", Map.of("refreshToken", rt1), null, 200);
		String at2 = second.get("accessToken").asText();
		String rt2 = second.get("refreshToken").asText();
		org.junit.jupiter.api.Assertions.assertNotEquals(rt1, rt2);

		// 2) access token cu bi vo hieu hoa, access token moi dung duoc
		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", at1));
		org.junit.jupiter.api.Assertions.assertEquals(200, getStatus("/users/me", at2));

		// 3) dung lai refresh token cu -> bi tu choi VA thu hoi toan bo token cua user
		postJson("/auth/refresh", Map.of("refreshToken", rt1), null, 401);
		postJson("/auth/refresh", Map.of("refreshToken", rt2), null, 401);
		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", at2));
	}

	@Test
	void logout_revokesAccessAndRefreshToken() throws Exception {
		String email = newEmail();
		signup(email);
		JsonNode t = login(email);
		String at = t.get("accessToken").asText();
		String rt = t.get("refreshToken").asText();

		postJson("/auth/logout", Map.of(), at, 200);

		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", at));
		postJson("/auth/refresh", Map.of("refreshToken", rt), null, 401);
	}

	@Test
	void revoke_refreshToken_revokesWholeSession_butNotOtherSessions() throws Exception {
		String email = newEmail();
		signup(email);
		JsonNode a = login(email); // phien A
		JsonNode b = login(email); // phien B

		// dung access token phien B de thu hoi refresh token phien A
		postJson("/auth/revoke", Map.of("token", a.get("refreshToken").asText()), b.get("accessToken").asText(), 200);

		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", a.get("accessToken").asText()));
		postJson("/auth/refresh", Map.of("refreshToken", a.get("refreshToken").asText()), null, 401);
		org.junit.jupiter.api.Assertions.assertEquals(200, getStatus("/users/me", b.get("accessToken").asText()));
	}

	@Test
	void cannotRevokeSomeoneElsesToken() throws Exception {
		String e1 = newEmail();
		String e2 = newEmail();
		signup(e1);
		signup(e2);
		JsonNode u1 = login(e1);
		JsonNode u2 = login(e2);

		postJson("/auth/revoke", Map.of("token", u1.get("refreshToken").asText()), u2.get("accessToken").asText(), 403);
		org.junit.jupiter.api.Assertions.assertEquals(200, getStatus("/users/me", u1.get("accessToken").asText()));
	}

	@Test
	void logoutAll_revokesEverySession() throws Exception {
		String email = newEmail();
		signup(email);
		JsonNode a = login(email);
		JsonNode b = login(email);

		postJson("/auth/logout-all", Map.of(), a.get("accessToken").asText(), 200);

		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", a.get("accessToken").asText()));
		org.junit.jupiter.api.Assertions.assertEquals(401, getStatus("/users/me", b.get("accessToken").asText()));
		postJson("/auth/refresh", Map.of("refreshToken", b.get("refreshToken").asText()), null, 401);
	}
}
