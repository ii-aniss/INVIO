package com.example.stock;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.BonSortie;
import com.example.stock.domain.Categorie;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.Unite;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.repository.UniteRepository;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonSortieService;
import com.example.stock.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:stock-dashboard-routes;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
class StockDashboardControllerTests {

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
	private BonLivraisonRepository bonLivraisonRepository;

	@Autowired
	private BonSortieRepository bonSortieRepository;

	@Autowired
	private BonLivraisonService bonLivraisonService;

	@Autowired
	private BonSortieService bonSortieService;

	@Autowired
	private StockService stockService;

	@Test
	void stockAndDashboardViewsReflectMovementDerivedStateCountsFiltersAndSources() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		Fournisseur fournisseur = fournisseurRepository.saveAndFlush(new Fournisseur("Fournisseur stock " + suffix));
		ServiceBeneficiaire service = serviceBeneficiaireRepository
				.saveAndFlush(new ServiceBeneficiaire("Service stock " + suffix));
		Categorie categorie = categorieRepository.saveAndFlush(new Categorie("Catégorie stock " + suffix));
		Unite unite = uniteRepository.saveAndFlush(new Unite("Unité stock " + suffix));
		Produit faible = creerProduit("FAIBLE-" + suffix, "Produit faible " + suffix, 5, categorie, unite);
		Produit rupture = creerProduit("RUPTURE-" + suffix, "Produit rupture " + suffix, 4, categorie, unite);
		Produit normal = creerProduit("NORMAL-" + suffix, "Produit normal " + suffix, 2, categorie, unite);

		BonLivraison entreeFaible = bonLivraisonService.creer("BL-FAIBLE-" + suffix, fournisseur.getId(),
				LocalDate.now(), null, List.of(new BonLivraisonService.LigneSaisie(faible.getId(), 7, 2.0)));
		bonLivraisonService.valider(entreeFaible.getId());
		BonLivraison entreeNormale = bonLivraisonService.creer("BL-NORMAL-" + suffix, fournisseur.getId(),
				LocalDate.now(), null, List.of(new BonLivraisonService.LigneSaisie(normal.getId(), 3, 2.0)));
		bonLivraisonService.valider(entreeNormale.getId());
		BonSortie sortieFaible = bonSortieService.creer("BS-FAIBLE-" + suffix, service.getId(),
				LocalDate.now(), null, List.of(new BonSortieService.LigneSaisie(faible.getId(), 2)));
		bonSortieService.valider(sortieFaible.getId());

		assertThat(stockService.stockActuel(faible.getId())).isEqualTo(5);
		assertThat(stockService.stockActuel(rupture.getId())).isZero();
		assertThat(stockService.stockActuel(normal.getId())).isEqualTo(3);

		var stockPage = mockMvc.perform(get("/stock")
				.with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(view().name("stock/etat"))
				.andReturn();
		assertThat(stockPage.getResponse().getContentAsString())
				.contains("data-stock-state=\"faible\"")
				.contains("data-stock-state=\"rupture\"")
				.contains("data-stock-state=\"normal\"");

		MvcResult dashboard = mockMvc.perform(get("/")
				.with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(view().name("dashboard/index"))
				.andReturn();
		Map<String, Object> model = dashboard.getModelAndView().getModel();
		assertThat(((Number) model.get("produitsCount")).longValue()).isEqualTo(produitRepository.count());
		assertThat(model.get("fournisseursCount")).isEqualTo(fournisseurRepository.count());
		assertThat(model.get("servicesCount")).isEqualTo(serviceBeneficiaireRepository.count());
		assertThat(model.get("blValides")).isEqualTo(bonLivraisonRepository.countByStatut(StatutDocument.VALIDÉ));
		assertThat(model.get("bsValides")).isEqualTo(bonSortieRepository.countByStatut(StatutDocument.VALIDÉ));
		Map<?, ?> stocks = (Map<?, ?>) model.get("stocks");
		assertThat(stocks.get(faible.getId())).isEqualTo(5);
		assertThat(stocks.get(rupture.getId())).isEqualTo(0);
		assertThat(stocks.get(normal.getId())).isEqualTo(3);
		List<?> lowStock = (List<?>) model.get("lowStock");
		assertThat(lowStock.stream().map(Produit.class::cast).map(Produit::getId).toList())
				.contains(faible.getId(), rupture.getId())
				.doesNotContain(normal.getId());
		String dashboardHtml = dashboard.getResponse().getContentAsString();
		int categoryStart = dashboardHtml.indexOf("Répartition par catégorie");
		int categoryEnd = dashboardHtml.indexOf("</section>", categoryStart);
		String categorySection = dashboardHtml.substring(categoryStart, categoryEnd);
		assertThat(dashboardHtml)
				.contains("Catégorie stock " + suffix)
				.contains("3 produit(s)")
				.doesNotContain("cat-stacked-bar", "cat-pct")
				.contains("href=\"/bons-livraison/" + entreeFaible.getId() + "\"")
				.contains("href=\"/bons-sortie/" + sortieFaible.getId() + "\"");
		assertThat(categorySection).doesNotContain("%");

		MvcResult filteredHistory = mockMvc.perform(get("/stock/mouvements")
				.param("produitId", faible.getId().toString())
				.with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(view().name("stock/mouvements"))
				.andReturn();
		assertThat(filteredHistory.getResponse().getContentAsString())
				.contains("BL-FAIBLE-" + suffix)
				.contains("BS-FAIBLE-" + suffix)
				.doesNotContain("BL-NORMAL-" + suffix)
				.contains("href=\"/bons-livraison/" + entreeFaible.getId() + "\"")
				.contains("href=\"/bons-sortie/" + sortieFaible.getId() + "\"");
	}

	private Produit creerProduit(String code, String designation, int seuil, Categorie categorie, Unite unite) {
		Produit produit = new Produit(code, designation);
		produit.setCategorie(categorie);
		produit.setUnite(unite);
		produit.setSeuilAlerte(seuil);
		return produitRepository.saveAndFlush(produit);
	}
}