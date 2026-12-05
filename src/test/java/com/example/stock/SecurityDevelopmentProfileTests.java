package com.example.stock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
		"spring.datasource.url=jdbc:h2:mem:security-dev-console;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class SecurityDevelopmentProfileTests {

	@Autowired
	private MockMvc mockMvc;

	@Value("${local.server.port}")
	private int port;

	@Test
	void developmentConsoleIsAdminOnlyAndServedWithSameOriginFrames() throws Exception {
		mockMvc.perform(get("/h2-console/").with(user("viewer").roles("USER")))
				.andExpect(status().isForbidden());

		CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
		HttpClient client = HttpClient.newBuilder()
				.cookieHandler(cookies)
				.followRedirects(HttpClient.Redirect.NEVER)
				.build();
		String baseUrl = "http://localhost:" + port;
		HttpResponse<String> loginPage = client.send(HttpRequest.newBuilder(URI.create(baseUrl + "/login")).GET().build(),
				HttpResponse.BodyHandlers.ofString());
		assertThat(loginPage.statusCode()).isEqualTo(200);
		Matcher csrfToken = Pattern.compile("<input[^>]*name=\"_csrf\"[^>]*value=\"([^\"]+)\"[^>]*>")
				.matcher(loginPage.body());
		assertThat(csrfToken.find()).isTrue();

		String credentials = "username=admin&password=admin123&_csrf="
				+ URLEncoder.encode(csrfToken.group(1), StandardCharsets.UTF_8);
		HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());
		assertThat(login.statusCode()).isBetween(300, 399);

		HttpResponse<String> console = client.send(
				HttpRequest.newBuilder(URI.create(baseUrl + "/h2-console/")).GET().build(),
				HttpResponse.BodyHandlers.ofString());
		assertThat(console.statusCode()).isEqualTo(200);
		assertThat(console.headers().firstValue("X-Frame-Options")).contains("SAMEORIGIN");
	}
}