package com.example.stock.config;

import com.example.stock.domain.Categorie;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.Unite;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonSortieService;
import com.example.stock.service.CategorieService;
import com.example.stock.service.FournisseurService;
import com.example.stock.service.ProduitService;
import com.example.stock.service.ServiceBeneficiaireService;
import com.example.stock.service.UniteService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@Order(1)
public class DataSeeder implements CommandLineRunner {

	private final FournisseurRepository fournisseurRepository;
	private final ProduitRepository produitRepository;
	private final BonLivraisonRepository bonLivraisonRepository;
	private final BonSortieRepository bonSortieRepository;
	private final String datasourceUrl;
	private final FournisseurService fournisseurService;
	private final ServiceBeneficiaireService serviceBeneficiaireService;
	private final CategorieService categorieService;
	private final UniteService uniteService;
	private final ProduitService produitService;
	private final BonLivraisonService bonLivraisonService;
	private final BonSortieService bonSortieService;

	public DataSeeder(FournisseurRepository fournisseurRepository, ProduitRepository produitRepository,
			BonLivraisonRepository bonLivraisonRepository, BonSortieRepository bonSortieRepository,
			@Value("${spring.datasource.url:}") String datasourceUrl, FournisseurService fournisseurService,
			ServiceBeneficiaireService serviceBeneficiaireService, CategorieService categorieService,
			UniteService uniteService, ProduitService produitService, BonLivraisonService bonLivraisonService,
			BonSortieService bonSortieService) {
		this.fournisseurRepository = fournisseurRepository;
		this.produitRepository = produitRepository;
		this.bonLivraisonRepository = bonLivraisonRepository;
		this.bonSortieRepository = bonSortieRepository;
		this.datasourceUrl = datasourceUrl;
		this.fournisseurService = fournisseurService;
		this.serviceBeneficiaireService = serviceBeneficiaireService;
		this.categorieService = categorieService;
		this.uniteService = uniteService;
		this.produitService = produitService;
		this.bonLivraisonService = bonLivraisonService;
		this.bonSortieService = bonSortieService;
	}

	@Override
	@Transactional
	public void run(String... args) {
		System.out.println("DataSeeder started...");
		if (datasourceUrl.startsWith("jdbc:h2:mem:")) {
			System.out.println("DataSeeder skipped: in-memory database.");
			return;
		}

		Fournisseur fournisseurPapier = creerFournisseur("Sarl Papier Jijel", "0550 12 34 56",
				"contact@papier-jijel.dz", "Zone d'activité, Jijel");
		Fournisseur fournisseurAlpha = creerFournisseur("Alpha Distribution", "0561 23 45 67",
				"commercial@alpha-distribution.dz", "Rue des Frères Bouadou, Constantine");
		Fournisseur fournisseurInformatique = creerFournisseur("Informatique & Services", "0555 98 76 54",
				"ventes@informatique-services.dz", "Boulevard Krim Belkacem, Béjaïa");

		ServiceBeneficiaire serviceInformatique = obtenirServiceBeneficiaire("Service Informatique",
				"Responsable informatique", "034 44 12 30");
		obtenirServiceBeneficiaire("Direction Générale", "Secrétariat de direction", null);
		obtenirServiceBeneficiaire("Service Comptabilité", "Chef comptable", null);

		Categorie bureautique = obtenirCategorie("Bureautique");
		Categorie informatique = obtenirCategorie("Informatique");
		Categorie consommables = obtenirCategorie("Consommables");
		Categorie mobilier = obtenirCategorie("Mobilier");

		Unite boite = obtenirUnite("Boîte");
		Unite piece = obtenirUnite("Pièce");
		Unite ram = obtenirUnite("Ram");

		Produit papierA4 = creerProduit("PAP-A4-80", "Papier A4 80g", 10, 650.0,
				bureautique, ram, fournisseurPapier);
		Produit styloBic = creerProduit("STY-BIC-BLEU", "Stylo BIC Bleu", 5, 60.0,
				bureautique, piece, fournisseurAlpha);
		Produit encreHp = creerProduit("ENC-HP-NOIR", "Encre HP Noir", 5, 6_500.0,
				consommables, boite, fournisseurInformatique);
		creerProduit("CLAV-USB-001", "Clavier USB", 3, 2_200.0,
				informatique, piece, fournisseurInformatique);
		creerProduit("SOUR-USB-001", "Souris USB", 3, 1_200.0,
				informatique, piece, fournisseurInformatique);
		creerProduit("CHAI-BUR-001", "Chaise de bureau", 2, 12_500.0,
				mobilier, piece, fournisseurAlpha);

		creerEtValiderLivraison("BL-DEMO-PAPIER-001", fournisseurPapier, LocalDate.now().minusDays(18),
				"Approvisionnement mensuel en ramettes A4",
				List.of(new BonLivraisonService.LigneSaisie(papierA4.getId(), 100, 650.0)));
		creerEtValiderLivraison("BL-DEMO-STYLOS-001", fournisseurAlpha, LocalDate.now().minusDays(12),
				"Fourniture de stylos pour les services",
				List.of(new BonLivraisonService.LigneSaisie(styloBic.getId(), 50, 60.0)));
		creerEtValiderSortie("BS-DEMO-PAPIER-001", serviceInformatique, LocalDate.now().minusDays(3),
				"Réapprovisionnement du service informatique",
				List.of(new BonSortieService.LigneSaisie(papierA4.getId(), 95)));
		creerBrouillonLivraison("BL-DEMO-ENCRE-BROUILLON", fournisseurInformatique, encreHp);
	}

	private Fournisseur creerFournisseur(String nom, String telephone, String email, String adresse) {
		return fournisseurRepository.findByNomIgnoreCase(nom).orElseGet(() -> {
			Fournisseur fournisseur = new Fournisseur(nom);
			fournisseur.setTelephone(telephone);
			fournisseur.setEmail(email);
			fournisseur.setAdresse(adresse);
			return fournisseurService.creer(fournisseur);
		});
	}

	private ServiceBeneficiaire obtenirServiceBeneficiaire(String nom, String responsable, String telephone) {
		return serviceBeneficiaireService.lister(null).stream()
				.filter(service -> service.getNom().equalsIgnoreCase(nom))
				.findFirst()
				.orElseGet(() -> {
					ServiceBeneficiaire service = new ServiceBeneficiaire(nom);
					service.setResponsable(responsable);
					service.setTelephone(telephone);
					return serviceBeneficiaireService.creer(service);
				});
	}

	private Categorie obtenirCategorie(String nom) {
		return categorieService.lister().stream()
				.filter(categorie -> categorie.getNom().equalsIgnoreCase(nom))
				.findFirst()
				.orElseGet(() -> categorieService.creer(new Categorie(nom)));
	}

	private Unite obtenirUnite(String nom) {
		return uniteService.lister().stream()
				.filter(unite -> unite.getNom().equalsIgnoreCase(nom))
				.findFirst()
				.orElseGet(() -> uniteService.creer(new Unite(nom)));
	}

	private Produit creerProduit(String code, String designation, int seuilAlerte, double prixUnitaire,
			Categorie categorie, Unite unite, Fournisseur fournisseur) {
		return produitRepository.findByCodeIgnoreCase(code).orElseGet(() -> {
			Produit produit = new Produit(code, designation);
			produit.setSeuilAlerte(seuilAlerte);
			produit.setPrixUnitaire(prixUnitaire);
			return produitService.creer(produit, categorie.getId(), unite.getId(), fournisseur.getId());
		});
	}

	private void creerEtValiderLivraison(String reference, Fournisseur fournisseur, LocalDate date, String commentaire,
			List<BonLivraisonService.LigneSaisie> lignes) {
		if (bonLivraisonRepository.findByReferenceIgnoreCase(reference).isEmpty()) {
			var livraison = bonLivraisonService.creer(reference, fournisseur.getId(), date, commentaire, lignes);
			bonLivraisonService.valider(livraison.getId());
		}
	}

	private void creerEtValiderSortie(String reference, ServiceBeneficiaire service, LocalDate date, String commentaire,
			List<BonSortieService.LigneSaisie> lignes) {
		if (bonSortieRepository.findByReferenceIgnoreCase(reference).isEmpty()) {
			var sortie = bonSortieService.creer(reference, service.getId(), date, commentaire, lignes);
			bonSortieService.valider(sortie.getId());
		}
	}

	private void creerBrouillonLivraison(String reference, Fournisseur fournisseur, Produit produit) {
		if (bonLivraisonRepository.findByReferenceIgnoreCase(reference).isEmpty()) {
			bonLivraisonService.creer(reference, fournisseur.getId(), LocalDate.now(),
					"Livraison d'encre en attente de validation",
					List.of(new BonLivraisonService.LigneSaisie(produit.getId(), 6, 6_500.0)));
		}
	}
}