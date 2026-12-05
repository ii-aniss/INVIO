package com.example.stock;

import com.example.stock.domain.Categorie;
import com.example.stock.domain.Document;
import com.example.stock.domain.LigneDocument;
import com.example.stock.domain.Mouvement;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.StatutDocumentLegacy;
import com.example.stock.domain.TypeDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.domain.Unite;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.DocumentRepository;
import com.example.stock.repository.MouvementRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.repository.UniteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
		"spring.datasource.url=jdbc:h2:mem:invio-phase3;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class ProduitsEtServicesControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CategorieRepository categorieRepository;

	@Autowired
	private UniteRepository uniteRepository;

	@Autowired
	private ProduitRepository produitRepository;

	@Autowired
	private ServiceBeneficiaireRepository serviceBeneficiaireRepository;

	@Autowired
	private DocumentRepository documentRepository;

	@Autowired
	private MouvementRepository mouvementRepository;

	private RequestPostProcessor admin() {
		return user("admin").roles("ADMIN");
	}

	@Test
	void supportsCategoryUnitAndProductCrudWithRelationshipsAndValidation() throws Exception {
		String suffix = UUID.randomUUID().toString();
		String categoryName = "Catégorie phase 3 " + suffix;
		String unitName = "U3-" + suffix;

		mockMvc.perform(get("/categories/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("categories/form"));
		mockMvc.perform(post("/categories").with(admin()).with(csrf()).param("nom", " "))
				.andExpect(status().isOk())
				.andExpect(view().name("categories/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("nom de la catégorie est obligatoire")));
		mockMvc.perform(post("/categories").with(admin()).with(csrf()).param("nom", categoryName))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/categories"));
		Categorie categorie = categorieRepository.findByNomIgnoreCase(categoryName).orElseThrow();
		String updatedCategoryName = categoryName + " modifiée";
		mockMvc.perform(post("/categories/{id}/modifier", categorie.getId()).with(admin()).with(csrf())
				.param("nom", updatedCategoryName))
				.andExpect(status().is3xxRedirection());
		categorie = categorieRepository.findByNomIgnoreCase(updatedCategoryName).orElseThrow();

		mockMvc.perform(get("/unites/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("unites/form"));
		mockMvc.perform(post("/unites").with(admin()).with(csrf()).param("nom", unitName))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/unites"));
		Unite unite = uniteRepository.findByNomIgnoreCase(unitName).orElseThrow();
		String updatedUnitName = unitName + " modifiée";
		mockMvc.perform(post("/unites/{id}/modifier", unite.getId()).with(admin()).with(csrf())
				.param("nom", updatedUnitName))
				.andExpect(status().is3xxRedirection());
		unite = uniteRepository.findByNomIgnoreCase(updatedUnitName).orElseThrow();

		mockMvc.perform(get("/produits/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("produits/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(updatedCategoryName)))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(updatedUnitName)));
		String code = "P3-" + suffix;
		mockMvc.perform(post("/produits").with(admin()).with(csrf())
				.param("code", "")
				.param("designation", "Produit invalide")
				.param("prixUnitaire", "1.25")
				.param("seuilAlerte", "-1")
				.param("categorieId", categorie.getId().toString())
				.param("uniteId", unite.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("produits/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("code du produit est obligatoire")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("doit être positif ou nul.")));
		assertThat(produitRepository.findByCodeIgnoreCase(code)).isEmpty();

		mockMvc.perform(post("/produits").with(admin()).with(csrf())
				.param("code", code)
				.param("designation", "Produit phase 3")
				.param("prixUnitaire", "1.25")
				.param("seuilAlerte", "4")
				.param("categorieId", categorie.getId().toString())
				.param("uniteId", unite.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/produits"));
		Produit produit = produitRepository.findByCodeIgnoreCase(code).orElseThrow();
		assertThat(produit.getCategorie().getId()).isEqualTo(categorie.getId());
		assertThat(produit.getUnite().getId()).isEqualTo(unite.getId());
		assertThat(produit.getSeuilAlerte()).isEqualTo(4);

		mockMvc.perform(post("/categories/{id}/supprimer", categorie.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/categories"))
				.andExpect(flash().attribute("erreur", org.hamcrest.Matchers.containsString("utilisée par des produits")));
		mockMvc.perform(post("/unites/{id}/supprimer", unite.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/unites"))
				.andExpect(flash().attribute("erreur", org.hamcrest.Matchers.containsString("utilisée par des produits")));
		assertThat(categorieRepository.existsById(categorie.getId())).isTrue();
		assertThat(uniteRepository.existsById(unite.getId())).isTrue();

		mockMvc.perform(post("/produits/{id}/modifier", produit.getId()).with(admin()).with(csrf())
				.param("code", code)
				.param("designation", "Produit phase 3 modifié")
				.param("prixUnitaire", "2.50")
				.param("seuilAlerte", "6")
				.param("categorieId", categorie.getId().toString())
				.param("uniteId", unite.getId().toString()))
				.andExpect(status().is3xxRedirection());
		assertThat(produitRepository.findById(produit.getId()).orElseThrow().getDesignation())
				.isEqualTo("Produit phase 3 modifié");

		mockMvc.perform(post("/produits/{id}/supprimer", produit.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/produits"));
		assertThat(produitRepository.existsById(produit.getId())).isFalse();
		mockMvc.perform(post("/categories/{id}/supprimer", categorie.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/categories"));
		mockMvc.perform(post("/unites/{id}/supprimer", unite.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/unites"));
		assertThat(categorieRepository.existsById(categorie.getId())).isFalse();
		assertThat(uniteRepository.existsById(unite.getId())).isFalse();
	}

	@Test
	void supportsServiceCrudAndPreventsDeletingServiceReferencedByDocuments() throws Exception {
		String name = "Service phase 3 " + UUID.randomUUID();
		mockMvc.perform(get("/services/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("services/form"));
		mockMvc.perform(post("/services").with(admin()).with(csrf()).param("nom", " "))
				.andExpect(status().isOk())
				.andExpect(view().name("services/form"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("nom du service bénéficiaire est obligatoire")));
		mockMvc.perform(post("/services").with(admin()).with(csrf())
				.param("nom", name)
				.param("responsable", "Responsable phase 3")
				.param("telephone", "0550123456"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/services"));
		ServiceBeneficiaire service = serviceBeneficiaireRepository.findAllByOrderByNomAsc().stream()
				.filter(item -> item.getNom().equals(name)).findFirst().orElseThrow();

		mockMvc.perform(post("/services/{id}/modifier", service.getId()).with(admin()).with(csrf())
				.param("nom", name + " modifié")
				.param("responsable", "Nouveau responsable")
				.param("telephone", "0550765432"))
				.andExpect(status().is3xxRedirection());
		service = serviceBeneficiaireRepository.findById(service.getId()).orElseThrow();
		assertThat(service.getResponsable()).isEqualTo("Nouveau responsable");
		assertThat(service.getTelephone()).isEqualTo("0550765432");

		Document document = new Document("BS-" + UUID.randomUUID(), TypeDocument.BS);
		document.setServiceBeneficiaire(service);
		document.setStatut(StatutDocumentLegacy.BROUILLON);
		documentRepository.saveAndFlush(document);
		mockMvc.perform(post("/services/{id}/supprimer", service.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/services"))
				.andExpect(flash().attribute("erreur", org.hamcrest.Matchers.containsString("associé à des documents")));
		assertThat(serviceBeneficiaireRepository.existsById(service.getId())).isTrue();

		ServiceBeneficiaire sansReference = serviceBeneficiaireRepository
				.saveAndFlush(new ServiceBeneficiaire("Service sans référence " + UUID.randomUUID()));
		mockMvc.perform(post("/services/{id}/supprimer", sansReference.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/services"));
		assertThat(serviceBeneficiaireRepository.existsById(sansReference.getId())).isFalse();
	}

	@Test
	void preventsDeletingProductsReferencedByDocumentLinesOrStockMovements() throws Exception {
		Categorie categorie = categorieRepository.saveAndFlush(new Categorie("Catégorie références " + UUID.randomUUID()));
		Unite unite = uniteRepository.saveAndFlush(new Unite("U-ref-" + UUID.randomUUID()));
		Produit lieParDocument = produitRepository.saveAndFlush(creerProduit("DOC-" + UUID.randomUUID(), categorie, unite));
		Document documentAvecLigne = new Document("BL-" + UUID.randomUUID(), TypeDocument.BL);
		LigneDocument ligne = new LigneDocument(lieParDocument, 2, 1.0);
		ligne.setDocument(documentAvecLigne);
		documentAvecLigne.getLignes().add(ligne);
		documentRepository.saveAndFlush(documentAvecLigne);

		Produit lieParMouvement = produitRepository.saveAndFlush(creerProduit("MVT-" + UUID.randomUUID(), categorie, unite));
		Document documentMouvement = documentRepository.saveAndFlush(
				new Document("BL-" + UUID.randomUUID(), TypeDocument.BL));
		mouvementRepository.saveAndFlush(new Mouvement(lieParMouvement, TypeMouvement.ENTREE, 1, documentMouvement));

		mockMvc.perform(post("/produits/{id}/supprimer", lieParDocument.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/produits"))
				.andExpect(flash().attribute("erreur", org.hamcrest.Matchers.containsString("référencé par des documents")));
		mockMvc.perform(post("/produits/{id}/supprimer", lieParMouvement.getId()).with(admin()).with(csrf()))
				.andExpect(redirectedUrl("/produits"))
				.andExpect(flash().attribute("erreur", org.hamcrest.Matchers.containsString("mouvements de stock")));

		assertThat(produitRepository.existsById(lieParDocument.getId())).isTrue();
		assertThat(produitRepository.existsById(lieParMouvement.getId())).isTrue();
		assertThat(documentRepository.existsById(documentAvecLigne.getId())).isTrue();
	}

	private Produit creerProduit(String code, Categorie categorie, Unite unite) {
		Produit produit = new Produit(code, "Produit test phase 3");
		produit.setCategorie(categorie);
		produit.setUnite(unite);
		produit.setPrixUnitaire(1.0);
		produit.setSeuilAlerte(0);
		return produit;
	}
}