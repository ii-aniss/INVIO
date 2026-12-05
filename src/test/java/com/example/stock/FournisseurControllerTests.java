package com.example.stock;

import com.example.stock.domain.Document;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.TypeDocument;
import com.example.stock.repository.DocumentRepository;
import com.example.stock.repository.FournisseurRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:fournisseurs-phase2;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
class FournisseurControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private FournisseurRepository fournisseurRepository;

	@Autowired
	private DocumentRepository documentRepository;

	private Long fournisseurId;
	private Long documentId;

	private RequestPostProcessor admin() {
		return user("admin").roles("ADMIN");
	}

	@AfterEach
	void nettoyerDonneesDeTest() {
		if (documentId != null) {
			documentRepository.deleteById(documentId);
		}
		if (fournisseurId != null) {
			fournisseurRepository.deleteById(fournisseurId);
		}
	}

	@Test
	void supportsListDetailsCreateEditAndDelete() throws Exception {
		String nom = "Fournisseur phase 2 " + UUID.randomUUID();

		mockMvc.perform(get("/fournisseurs").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/liste"));
		mockMvc.perform(get("/fournisseurs/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/form"));

		mockMvc.perform(post("/fournisseurs").with(admin()).with(csrf())
				.param("nom", nom)
				.param("contact", "Nadia")
				.param("telephone", "0550123456")
				.param("email", "nadia@example.test")
				.param("adresse", "Jijel"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/fournisseurs"));
		Fournisseur fournisseur = fournisseurRepository.findByNomIgnoreCase(nom).orElseThrow();
		fournisseurId = fournisseur.getId();

		mockMvc.perform(get("/fournisseurs/{id}", fournisseurId).with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/details"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(nom)));
		mockMvc.perform(get("/fournisseurs/{id}/modifier", fournisseurId).with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/form"));

		String nomModifie = nom + " modifié";
		mockMvc.perform(post("/fournisseurs/{id}/modifier", fournisseurId).with(admin()).with(csrf())
				.param("nom", nomModifie)
				.param("contact", "Nadia B.")
				.param("telephone", "0550765432")
				.param("email", "nadia.b@example.test")
				.param("adresse", "Taher"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/fournisseurs"));
		assertThat(fournisseurRepository.findById(fournisseurId).orElseThrow().getNom()).isEqualTo(nomModifie);

		mockMvc.perform(post("/fournisseurs/{id}/supprimer", fournisseurId).with(admin()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/fournisseurs"));
		assertThat(fournisseurRepository.existsById(fournisseurId)).isFalse();
		fournisseurId = null;
	}

	@Test
	void rejectsInvalidEmailAndCaseInsensitiveDuplicateName() throws Exception {
		String nom = "Fournisseur unique " + UUID.randomUUID();
		Fournisseur existing = fournisseurRepository.saveAndFlush(new Fournisseur(nom));
		fournisseurId = existing.getId();
		Fournisseur autre = fournisseurRepository.saveAndFlush(
				new Fournisseur("Fournisseur distinct " + UUID.randomUUID()));
		long countBefore = fournisseurRepository.count();

		mockMvc.perform(post("/fournisseurs").with(admin()).with(csrf())
				.param("nom", "Autre fournisseur " + UUID.randomUUID())
				.param("email", "adresse-invalide"))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("email du fournisseur est invalide")));
		assertThat(fournisseurRepository.count()).isEqualTo(countBefore);

		mockMvc.perform(post("/fournisseurs").with(admin()).with(csrf())
				.param("nom", nom.toUpperCase()))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("déjà ce nom")));
		assertThat(fournisseurRepository.findAll().stream()
				.filter(f -> f.getNom().equalsIgnoreCase(nom)).count()).isEqualTo(1);

		mockMvc.perform(post("/fournisseurs/{id}/modifier", autre.getId()).with(admin()).with(csrf())
				.param("nom", nom.toUpperCase()))
				.andExpect(status().isOk())
				.andExpect(view().name("fournisseurs/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("déjà ce nom")));
		assertThat(fournisseurRepository.findById(autre.getId()).orElseThrow().getNom()).isEqualTo(autre.getNom());
		fournisseurRepository.deleteById(autre.getId());
	}

	@Test
	void preventsDeletingSupplierReferencedByDeliveryDocument() throws Exception {
		Fournisseur fournisseur = fournisseurRepository.saveAndFlush(
				new Fournisseur("Fournisseur document " + UUID.randomUUID()));
		fournisseurId = fournisseur.getId();
		Document document = new Document("BL-" + UUID.randomUUID(), TypeDocument.BL);
		document.setFournisseur(fournisseur);
		documentId = documentRepository.saveAndFlush(document).getId();

		mockMvc.perform(post("/fournisseurs/{id}/supprimer", fournisseurId).with(admin()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/fournisseurs"))
				.andExpect(flash().attribute("erreur", org.hamcrest.Matchers.containsString("document")));

		assertThat(fournisseurRepository.existsById(fournisseurId)).isTrue();
		assertThat(documentRepository.existsById(documentId)).isTrue();
	}
}