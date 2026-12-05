package com.example.stock;

import com.example.stock.config.DocumentModelMigration;
import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.BonSortie;
import com.example.stock.domain.Categorie;
import com.example.stock.domain.Document;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.LigneBonLivraison;
import com.example.stock.domain.LigneDocument;
import com.example.stock.domain.Mouvement;
import com.example.stock.domain.MouvementStock;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.StatutDocumentLegacy;
import com.example.stock.domain.TypeDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.domain.Unite;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.DocumentRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.LigneDocumentRepository;
import com.example.stock.repository.MouvementRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.repository.UniteRepository;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonSortieService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:invio-phase5-migration;DB_CLOSE_DELAY=-1",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.h2.console.enabled=false"
})
class DocumentModelMigrationTests {

	@Autowired
	private DocumentModelMigration migration;

	@Autowired
	private DocumentRepository documentRepository;

	@Autowired
	private LigneDocumentRepository ligneDocumentRepository;

	@Autowired
	private MouvementRepository mouvementRepository;

	@Autowired
	private BonLivraisonRepository bonLivraisonRepository;

	@Autowired
	private BonSortieRepository bonSortieRepository;

	@Autowired
	private MouvementStockRepository mouvementStockRepository;

	@Autowired
	private BonLivraisonService bonLivraisonService;

	@Autowired
	private BonSortieService bonSortieService;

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

	@Test
	void migratesLegacyHeadersLinesMovementsStatusesAndTimestampsExactlyOnce() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		Fournisseur fournisseur = fournisseurRepository.saveAndFlush(new Fournisseur("Fournisseur migration " + suffix));
		ServiceBeneficiaire service = serviceBeneficiaireRepository
				.saveAndFlush(new ServiceBeneficiaire("Service migration " + suffix));
		Categorie categorie = categorieRepository.saveAndFlush(new Categorie("Catégorie migration " + suffix));
		Unite unite = uniteRepository.saveAndFlush(new Unite("Unité migration " + suffix));
		Produit produit = new Produit("MIG-" + suffix, "Produit migration " + suffix);
		produit.setCategorie(categorie);
		produit.setUnite(unite);
		produit.setPrixUnitaire(0.0);
		produit.setSeuilAlerte(0);
		Produit produitEnregistre = produitRepository.saveAndFlush(produit);

		String referenceLivraison = "LEG-BL-" + suffix;
		Document ancienneLivraison = new Document(referenceLivraison, TypeDocument.BL);
		ancienneLivraison.setDate(LocalDate.of(2024, 3, 10));
		ancienneLivraison.setFournisseur(fournisseur);
		ancienneLivraison.setStatut(StatutDocumentLegacy.VALIDE);
		LigneDocument ancienneLigne = new LigneDocument(produitEnregistre, 7, 2.5);
		ancienneLigne.setDocument(ancienneLivraison);
		ancienneLivraison.getLignes().add(ancienneLigne);
		ancienneLivraison = documentRepository.saveAndFlush(ancienneLivraison);
		ligneDocumentRepository.flush();

		LocalDateTime dateMouvement = LocalDateTime.of(2024, 3, 11, 9, 15, 30);
		Mouvement ancienMouvement = new Mouvement(produitEnregistre, TypeMouvement.ENTREE, 7, ancienneLivraison);
		ancienMouvement.setDate(dateMouvement);
		mouvementRepository.saveAndFlush(ancienMouvement);

		String referenceSortie = "LEG-BS-" + suffix;
		Document ancienneSortie = new Document(referenceSortie, TypeDocument.BS);
		ancienneSortie.setDate(LocalDate.of(2024, 3, 12));
		ancienneSortie.setServiceBeneficiaire(service);
		ancienneSortie.setStatut(StatutDocumentLegacy.ANNULE);
		documentRepository.saveAndFlush(ancienneSortie);

		ApplicationArguments arguments = new DefaultApplicationArguments(new String[0]);
		migration.run(arguments);

		BonLivraison livraisonMigree = bonLivraisonRepository.findByReferenceIgnoreCase(referenceLivraison).orElseThrow();
		BonLivraison livraisonDetaillee = bonLivraisonService.parId(livraisonMigree.getId());
		assertThat(livraisonDetaillee.getStatut()).isEqualTo(StatutDocument.VALIDÉ);
		assertThat(livraisonDetaillee.getDate()).isEqualTo(ancienneLivraison.getDate());
		assertThat(livraisonDetaillee.getLignes()).singleElement().satisfies(ligne -> {
			assertThat(ligne.getQuantite()).isEqualTo(7);
			assertThat(ligne.getPrixUnitaire()).isEqualTo(2.5);
			assertThat(ligne.getProduit().getId()).isEqualTo(produitEnregistre.getId());
		});

		BonSortie sortieMigree = bonSortieRepository.findByReferenceIgnoreCase(referenceSortie).orElseThrow();
		assertThat(bonSortieService.parId(sortieMigree.getId()).getStatut()).isEqualTo(StatutDocument.ANNULÉ);
		MouvementStock mouvementMigre = mouvementStockRepository.findByBonLivraisonId(livraisonMigree.getId())
				.getFirst();
		assertThat(mouvementMigre.getDate()).isEqualTo(dateMouvement);
		assertThat(mouvementMigre.getType()).isEqualTo(TypeMouvement.ENTREE);
		assertThat(mouvementMigre.getQuantite()).isEqualTo(7);
		assertThat(mouvementMigre.getBonLivraison().getId()).isEqualTo(livraisonMigree.getId());
		assertThat(mouvementMigre.getBonSortie()).isNull();

		long countAvantNouvelleTentative = mouvementStockRepository.count();
		migration.run(arguments);
		assertThat(mouvementStockRepository.count()).isEqualTo(countAvantNouvelleTentative);
	}
}