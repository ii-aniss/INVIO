package com.example.stock;

import com.example.stock.domain.Categorie;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.Unite;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.repository.UniteRepository;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonSortieService;
import com.example.stock.service.FournisseurService;
import com.example.stock.service.MetierException;
import com.example.stock.service.ProduitService;
import com.example.stock.service.ServiceBeneficiaireService;
import com.example.stock.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
		"spring.datasource.url=jdbc:h2:mem:document-workflow-routes;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
class DocumentWorkflowControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private FournisseurRepository fournisseurRepository;

	@Autowired
	private ServiceBeneficiaireRepository serviceBeneficiaireRepository;

	@Autowired
	private CategorieRepository categorieRepository;

	@Autowired
	private UniteRepository uniteRepository;

	@Autowired
	private ProduitRepository produitRepository;

	@Autowired
	private BonLivraisonService bonLivraisonService;

	@Autowired
	private BonSortieService bonSortieService;

	@Autowired
	private BonLivraisonRepository bonLivraisonRepository;

	@Autowired
	private BonSortieRepository bonSortieRepository;

	@Autowired
	private MouvementStockRepository mouvementStockRepository;

	@Autowired
	private StockService stockService;

	@Autowired
	private FournisseurService fournisseurService;

	@Autowired
	private ServiceBeneficiaireService serviceBeneficiaireService;

	@Autowired
	private ProduitService produitService;

	private RequestPostProcessor admin() {
		return user("admin").roles("ADMIN");
	}

	@Test
	void existingDocumentStockAndDashboardRoutesUseTheDedicatedWorkflow() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		Fournisseur fournisseur = fournisseurRepository.saveAndFlush(new Fournisseur("Fournisseur route " + suffix));
		ServiceBeneficiaire service = serviceBeneficiaireRepository
				.saveAndFlush(new ServiceBeneficiaire("Service route " + suffix));
		Categorie categorie = categorieRepository.saveAndFlush(new Categorie("Catégorie route " + suffix));
		Unite unite = uniteRepository.saveAndFlush(new Unite("Unité route " + suffix));
		Produit produit = new Produit("ROUTE-" + suffix, "Produit route " + suffix);
		produit.setCategorie(categorie);
		produit.setUnite(unite);
		produit.setPrixUnitaire(3.75);
		produit.setSeuilAlerte(1);
		produit = produitRepository.saveAndFlush(produit);
		Long produitId = produit.getId();

		mockMvc.perform(get("/bons-livraison/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("documents/bl-form"));
		mockMvc.perform(get("/bons-sortie/nouveau").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("documents/bs-form"));

		mockMvc.perform(post("/bons-livraison").with(admin()).with(csrf())
				.param("fournisseurId", fournisseur.getId().toString())
				.param("date", "2026-12-04")
				.param("produitId", produitId.toString(), produitId.toString())
				.param("quantite", "4", "6")
				.param("prixUnitaire", "3.75", "4.25"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/bons-livraison"))
				.andExpect(flash().attribute("succes", "Bon de livraison créé en brouillon."));
		var bonLivraison = bonLivraisonService.lister(null).stream()
				.filter(item -> item.getFournisseur().getId().equals(fournisseur.getId()))
				.findFirst().orElseThrow();
		assertThat(bonLivraison.getLignes()).hasSize(2);
		assertThat(bonLivraison.getLignes()).extracting("prixUnitaire").containsExactly(3.75, 4.25);

		mockMvc.perform(get("/bons-livraison/{id}", bonLivraison.getId()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("documents/bl-details"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("data-document-status=\"BROUILLON\"")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Fournisseur route " + suffix)))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Prix unitaire")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Modifier")));
		mockMvc.perform(get("/bons-livraison/{id}/modifier", bonLivraison.getId()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"prixUnitaire\"")));
		mockMvc.perform(post("/bons-livraison/{id}/modifier", bonLivraison.getId()).with(admin()).with(csrf())
				.param("fournisseurId", fournisseur.getId().toString())
				.param("date", "2026-12-03")
				.param("produitId", produitId.toString(), produitId.toString())
				.param("quantite", "5", "6")
				.param("prixUnitaire", "3.75", "4.25"))
				.andExpect(status().is3xxRedirection());
		bonLivraison = bonLivraisonService.parId(bonLivraison.getId());
		assertThat(bonLivraison.getLignes()).extracting("quantite").containsExactly(5, 6);

		mockMvc.perform(post("/bons-livraison/{id}/valider", bonLivraison.getId()).with(admin()).with(csrf()))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(get("/bons-livraison").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("documents/bl-liste"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("data-doc-statut=\"VALIDÉ\"")));
		assertThat(mouvementStockRepository.findByBonLivraisonId(bonLivraison.getId())).hasSize(2);
		mockMvc.perform(get("/bons-livraison/{id}", bonLivraison.getId()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("data-document-status=\"VALIDÉ\"")))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/modifier"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/annuler"))));

		mockMvc.perform(post("/bons-sortie").with(admin()).with(csrf())
				.param("serviceId", service.getId().toString())
				.param("date", "2026-12-04")
				.param("produitId", produitId.toString(), produitId.toString())
				.param("quantite", "1", "2"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/bons-sortie"));
		var bonSortie = bonSortieService.lister(null).stream()
				.filter(item -> item.getServiceBeneficiaire().getId().equals(service.getId()))
				.findFirst().orElseThrow();
		mockMvc.perform(get("/bons-sortie/{id}", bonSortie.getId()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("documents/bs-details"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("data-document-status=\"BROUILLON\"")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Service route " + suffix)))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Modifier")));
		mockMvc.perform(post("/bons-sortie/{id}/valider", bonSortie.getId()).with(admin()).with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertThat(mouvementStockRepository.findByBonSortieId(bonSortie.getId())).hasSize(2);
		assertThat(stockService.stockActuel(produitId)).isEqualTo(8);
		mockMvc.perform(get("/bons-sortie/{id}", bonSortie.getId()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("data-document-status=\"VALIDÉ\"")))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/modifier"))));

		mockMvc.perform(post("/bons-sortie").with(admin()).with(csrf())
				.param("serviceId", service.getId().toString())
				.param("date", "2026-12-04")
				.param("produitId", produitId.toString())
				.param("quantite", "1"))
				.andExpect(status().is3xxRedirection());
		var bonSortieAnnule = bonSortieService.lister(null).stream()
				.filter(item -> item.getServiceBeneficiaire().getId().equals(service.getId()))
				.filter(item -> item.getStatut().name().equals("BROUILLON"))
				.findFirst().orElseThrow();
		mockMvc.perform(post("/bons-sortie/{id}/annuler", bonSortieAnnule.getId()).with(admin()).with(csrf()))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(get("/bons-sortie/{id}", bonSortieAnnule.getId()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("data-document-status=\"ANNULÉ\"")))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("/valider"))));
		assertThat(mouvementStockRepository.findByBonSortieId(bonSortieAnnule.getId())).isEmpty();

		mockMvc.perform(get("/stock/mouvements").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("stock/mouvements"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Filtrer par produit")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(bonLivraison.getReference())));
		mockMvc.perform(get("/stock/mouvements").param("produitId", produitId.toString()).with(admin()))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("ROUTE-" + suffix)));
		mockMvc.perform(get("/stock").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("stock/etat"));
		mockMvc.perform(get("/").with(admin()))
				.andExpect(status().isOk())
				.andExpect(view().name("dashboard/index"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Produit route " + suffix)));

		mockMvc.perform(post("/bons-livraison").with(user("user").roles("USER")).with(csrf())
				.param("fournisseurId", fournisseur.getId().toString()))
				.andExpect(status().isForbidden());

		assertThat(bonLivraisonRepository.findById(bonLivraison.getId())).isPresent();
		assertThat(bonSortieRepository.findById(bonSortie.getId())).isPresent();
		assertThatThrownBy(() -> fournisseurService.supprimer(fournisseur.getId()))
				.isInstanceOf(MetierException.class)
				.hasMessageContaining("document");
		assertThatThrownBy(() -> serviceBeneficiaireService.supprimer(service.getId()))
				.isInstanceOf(MetierException.class)
				.hasMessageContaining("document");
		assertThatThrownBy(() -> produitService.supprimer(produitId))
				.isInstanceOf(MetierException.class)
				.hasMessageContaining("document");
	}
}