package com.example.stock;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.BonSortie;
import com.example.stock.domain.Categorie;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.MouvementStock;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.domain.Unite;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.LigneBonSortieRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.repository.UniteRepository;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonSortieService;
import com.example.stock.service.MetierException;
import com.example.stock.service.StockInsuffisantException;
import com.example.stock.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:invio-phase5-engine;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
class DocumentStockEngineTests {

	@Autowired
	private BonLivraisonService bonLivraisonService;

	@Autowired
	private BonSortieService bonSortieService;

	@Autowired
	private StockService stockService;

	@Autowired
	private BonSortieRepository bonSortieRepository;

	@Autowired
	private MouvementStockRepository mouvementStockRepository;

	@Autowired
	private LigneBonSortieRepository ligneBonSortieRepository;

	@Autowired
	private FournisseurRepository fournisseurRepository;

	@Autowired
	private ServiceBeneficiaireRepository serviceBeneficiaireRepository;

	@Autowired
	private ProduitRepository produitRepository;

	@Autowired
	private CategorieRepository categorieRepository;

	@Autowired
	private UniteRepository uniteRepository;

	@Test
	void deliveryValidationWritesOneEntryPerLineAndRepeatedValidationIsRejected() {
		Scenario scenario = creerScenario();
		BonLivraison bon = bonLivraisonService.creer("BL-" + cleCourte(scenario), scenario.fournisseur().getId(),
				LocalDate.now(), null, List.of(
						new BonLivraisonService.LigneSaisie(scenario.produitA().getId(), 2, 1.25),
						new BonLivraisonService.LigneSaisie(scenario.produitA().getId(), 3, 2.50),
						new BonLivraisonService.LigneSaisie(scenario.produitB().getId(), 1, 4.00)));

		assertThat(bon.getStatut()).isEqualTo(StatutDocument.BROUILLON);
		bonLivraisonService.valider(bon.getId());

		List<MouvementStock> mouvements = mouvementStockRepository.findByBonLivraisonId(bon.getId());
		assertThat(mouvements).hasSize(3).allSatisfy(mouvement -> {
			assertThat(mouvement.getType()).isEqualTo(TypeMouvement.ENTREE);
			assertThat(mouvement.getBonLivraison()).isNotNull();
			assertThat(mouvement.getBonSortie()).isNull();
		});
		assertThat(stockService.stockActuel(scenario.produitA().getId())).isEqualTo(5);
		assertThat(stockService.stockActuel(scenario.produitB().getId())).isEqualTo(1);

		assertThatThrownBy(() -> bonLivraisonService.valider(bon.getId()))
				.isInstanceOf(MetierException.class)
				.hasMessageContaining("brouillon");
		assertThat(mouvementStockRepository.findByBonLivraisonId(bon.getId())).hasSize(3);
	}

	@Test
	void exitValidationAggregatesRepeatedProductsAndLeavesDraftAndStockUnchangedWhenInsufficient() {
		Scenario scenario = creerScenario();
		BonLivraison entree = creerEtValiderEntree(scenario, 5);
		assertThat(entree.getStatut()).isEqualTo(StatutDocument.VALIDÉ);

		BonSortie sortie = bonSortieService.creer("BS-" + cleCourte(scenario), scenario.service().getId(),
				LocalDate.now(), null, List.of(
						new BonSortieService.LigneSaisie(scenario.produitA().getId(), 3),
						new BonSortieService.LigneSaisie(scenario.produitA().getId(), 3)));

		assertThatThrownBy(() -> bonSortieService.valider(sortie.getId()))
				.isInstanceOf(StockInsuffisantException.class)
				.hasMessageContaining("Stock insuffisant")
				.hasMessageContaining("demandé : 6");
		assertThat(bonSortieService.parId(sortie.getId()).getStatut()).isEqualTo(StatutDocument.BROUILLON);
		assertThat(mouvementStockRepository.findByBonSortieId(sortie.getId())).isEmpty();
		assertThat(stockService.stockActuel(scenario.produitA().getId())).isEqualTo(5);
	}

	@Test
	void exitValidationWritesOneExitPerRepeatedLineAndStockIsEntriesMinusExits() {
		Scenario scenario = creerScenario();
		creerEtValiderEntree(scenario, 10);
		BonSortie sortie = bonSortieService.creer("BS-" + cleCourte(scenario), scenario.service().getId(),
				LocalDate.now(), null, List.of(
						new BonSortieService.LigneSaisie(scenario.produitA().getId(), 2),
						new BonSortieService.LigneSaisie(scenario.produitA().getId(), 3)));

		bonSortieService.valider(sortie.getId());

		List<MouvementStock> mouvements = mouvementStockRepository.findByBonSortieId(sortie.getId());
		assertThat(mouvements).hasSize(2).allSatisfy(mouvement -> {
			assertThat(mouvement.getType()).isEqualTo(TypeMouvement.SORTIE);
			assertThat(mouvement.getBonSortie()).isNotNull();
			assertThat(mouvement.getBonLivraison()).isNull();
		});
		assertThat(stockService.stockActuel(scenario.produitA().getId())).isEqualTo(5);
		assertThat(bonSortieService.parId(sortie.getId()).getStatut()).isEqualTo(StatutDocument.VALIDÉ);
	}

	@Test
	void onlyDraftDocumentsCanBeEditedOrCancelledAndCancelledDocumentsNeverMoveStock() {
		Scenario scenario = creerScenario();
		BonLivraison annule = bonLivraisonService.creer("BL-CANCEL-" + cleCourte(scenario),
				scenario.fournisseur().getId(), LocalDate.now(), null,
				List.of(new BonLivraisonService.LigneSaisie(scenario.produitA().getId(), 2, 0.0)));
		bonLivraisonService.annuler(annule.getId());

		assertThat(bonLivraisonService.parId(annule.getId()).getStatut()).isEqualTo(StatutDocument.ANNULÉ);
		assertThat(mouvementStockRepository.findByBonLivraisonId(annule.getId())).isEmpty();
		assertThatThrownBy(() -> bonLivraisonService.valider(annule.getId()))
				.isInstanceOf(MetierException.class);
		assertThatThrownBy(() -> bonLivraisonService.modifier(annule.getId(), annule.getReference(),
				scenario.fournisseur().getId(), LocalDate.now(), null, List.of()))
				.isInstanceOf(MetierException.class);

		BonLivraison valide = creerEtValiderEntree(scenario, 4);
		assertThatThrownBy(() -> bonLivraisonService.modifier(valide.getId(), valide.getReference(),
				scenario.fournisseur().getId(), LocalDate.now(), null, List.of()))
				.isInstanceOf(MetierException.class);
		assertThatThrownBy(() -> bonLivraisonService.annuler(valide.getId()))
				.isInstanceOf(MetierException.class);
	}

	@Test
	void draftLineManagementSupportsReplacementAndRejectsEmptyOrInvalidValidation() {
		Scenario scenario = creerScenario();
		BonSortie brouillon = bonSortieService.creer("BS-DRAFT-" + cleCourte(scenario), scenario.service().getId(),
				LocalDate.now(), null, List.of());
		assertThat(brouillon.getLignes()).isEmpty();

		BonSortie avecLigne = bonSortieService.ajouterLigne(brouillon.getId(), scenario.produitA().getId(), 2);
		Long ancienneLigneId = avecLigne.getLignes().getFirst().getId();
		BonSortie remplace = bonSortieService.modifier(brouillon.getId(), brouillon.getReference(),
				scenario.service().getId(), LocalDate.now(), null,
				List.of(new BonSortieService.LigneSaisie(scenario.produitB().getId(), 4)));

		assertThat(remplace.getLignes()).hasSize(1);
		assertThat(remplace.getLignes().getFirst().getProduit().getId()).isEqualTo(scenario.produitB().getId());
		assertThat(ligneBonSortieRepository.findById(ancienneLigneId)).isEmpty();

		Long ligneRestanteId = remplace.getLignes().getFirst().getId();
		bonSortieService.retirerLigne(brouillon.getId(), ligneRestanteId);
		assertThatThrownBy(() -> bonSortieService.valider(brouillon.getId()))
				.isInstanceOf(MetierException.class)
				.hasMessageContaining("au moins une ligne");
		assertThatThrownBy(() -> bonSortieService.ajouterLigne(brouillon.getId(), scenario.produitA().getId(), 0))
				.isInstanceOf(MetierException.class)
				.hasMessageContaining("supérieure à zéro");
		assertThat(bonSortieService.parId(brouillon.getId()).getLignes()).isEmpty();
	}

	@Test
	void movementConstraintRequiresExactlyOneSourceWithMatchingMovementType() {
		Scenario scenario = creerScenario();
		BonSortie sortie = bonSortieService.creer("BS-CHECK-" + cleCourte(scenario), scenario.service().getId(),
				LocalDate.now(), null, List.of());

		MouvementStock sansSource = new MouvementStock(scenario.produitA(), TypeMouvement.ENTREE, 1,
				(BonLivraison) null);
		assertThatThrownBy(() -> mouvementStockRepository.saveAndFlush(sansSource))
				.isInstanceOf(DataIntegrityViolationException.class);

		MouvementStock typeIncorrect = new MouvementStock(scenario.produitA(), TypeMouvement.ENTREE, 1, sortie);
		assertThatThrownBy(() -> mouvementStockRepository.saveAndFlush(typeIncorrect))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private BonLivraison creerEtValiderEntree(Scenario scenario, int quantite) {
		BonLivraison entree = bonLivraisonService.creer("BL-IN-" + cleCourte(scenario),
				scenario.fournisseur().getId(), LocalDate.now(), null,
				List.of(new BonLivraisonService.LigneSaisie(scenario.produitA().getId(), quantite, 1.0)));
		bonLivraisonService.valider(entree.getId());
		return bonLivraisonService.parId(entree.getId());
	}

	private Scenario creerScenario() {
		String suffix = UUID.randomUUID().toString();
		Categorie categorie = categorieRepository.saveAndFlush(new Categorie("Catégorie " + suffix));
		Unite unite = uniteRepository.saveAndFlush(new Unite("Unité " + suffix));
		Fournisseur fournisseur = fournisseurRepository.saveAndFlush(new Fournisseur("Fournisseur " + suffix));
		ServiceBeneficiaire service = serviceBeneficiaireRepository
				.saveAndFlush(new ServiceBeneficiaire("Service " + suffix));
		Produit produitA = creerProduit(categorie, unite, "A-" + suffix);
		Produit produitB = creerProduit(categorie, unite, "B-" + suffix);
		return new Scenario(suffix, fournisseur, service, produitA, produitB);
	}

	private String cleCourte(Scenario scenario) {
		return scenario.suffix().substring(0, 8);
	}

	private Produit creerProduit(Categorie categorie, Unite unite, String suffix) {
		Produit produit = new Produit("P-" + suffix, "Produit " + suffix);
		produit.setCategorie(categorie);
		produit.setUnite(unite);
		produit.setPrixUnitaire(0.0);
		produit.setSeuilAlerte(0);
		return produitRepository.saveAndFlush(produit);
	}

	private record Scenario(String suffix, Fournisseur fournisseur, ServiceBeneficiaire service,
			Produit produitA, Produit produitB) {
	}
}