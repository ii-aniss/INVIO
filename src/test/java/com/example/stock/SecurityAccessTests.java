package com.example.stock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:security-access;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
class SecurityAccessTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void anonymousUsersAreRedirectedToCustomLogin() throws Exception {
		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(view().name("login"))
				.andExpect(content().string(containsString("name=\"_csrf\"")));

		mockMvc.perform(get("/"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/stock"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void inMemoryAdminCanLoginAndLogoutWithCsrfProtection() throws Exception {
		MvcResult login = mockMvc.perform(post("/login")
				.param("username", "admin")
				.param("password", "admin123")
				.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
		mockMvc.perform(get("/stock").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("stock/etat"));
		mockMvc.perform(get("/fournisseurs/nouveau").session(session)).andExpect(status().isOk());
		mockMvc.perform(get("/bons-livraison").session(session)).andExpect(status().isOk());

		mockMvc.perform(post("/logout").session(session))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/logout").session(session).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?logout"));
		mockMvc.perform(get("/").session(session))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void adminCanAccessManagementRoutes() throws Exception {
		mockMvc.perform(get("/fournisseurs/nouveau").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/produits/nouveau").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/bons-livraison").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/bons-sortie").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk());
	}

	@Test
	void userCanConsultOnlyDashboardAndStockAndDoesNotSeeAdminActions() throws Exception {
		var viewer = user("viewer").roles("USER");
		mockMvc.perform(get("/").with(viewer))
				.andExpect(status().isOk())
				.andExpect(view().name("dashboard/index"))
				.andExpect(content().string(containsString("Bonjour,")))
				.andExpect(content().string(not(containsString("/bons-livraison/nouveau"))))
				.andExpect(content().string(not(containsString("href=\"/produits\""))));
		mockMvc.perform(get("/stock").with(viewer)).andExpect(status().isOk());
		mockMvc.perform(get("/stock/mouvements").with(viewer)).andExpect(status().isOk());
		mockMvc.perform(get("/stock/alertes").with(viewer)).andExpect(status().isOk());

		mockMvc.perform(get("/fournisseurs").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(get("/produits").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(get("/categories").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(get("/unites").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(get("/services").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(get("/bons-livraison").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(get("/bons-sortie").with(viewer)).andExpect(status().isForbidden());
		mockMvc.perform(post("/fournisseurs").with(viewer).with(csrf()))
				.andExpect(status().isForbidden());
	}

	@Test
	void invalidCredentialsAreRejected() throws Exception {
		mockMvc.perform(post("/login")
				.param("username", "admin")
				.param("password", "wrong-password")
				.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void inMemoryUserCanLoginAndIsRestrictedToConsultationRoutes() throws Exception {
		MvcResult login = mockMvc.perform(post("/login")
				.param("username", "user")
				.param("password", "user123")
				.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
		mockMvc.perform(get("/stock/mouvements").session(session)).andExpect(status().isOk());
		mockMvc.perform(get("/fournisseurs").session(session)).andExpect(status().isForbidden());
		mockMvc.perform(post("/bons-sortie").session(session).with(csrf()))
				.andExpect(status().isForbidden());
	}

	@Test
	void h2ConsoleIsNotRegisteredOutsideDevelopmentProfile() throws Exception {
		mockMvc.perform(get("/h2-console/").with(user("admin").roles("ADMIN")))
				.andExpect(status().isNotFound());
	}
}