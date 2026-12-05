package com.example.stock.service;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.LigneBonLivraison;
import com.example.stock.domain.Produit;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ProduitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class BonLivraisonService {

	private static final DateTimeFormatter REFERENCE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.FRANCE);

	private final BonLivraisonRepository bonLivraisonRepository;
	private final BonSortieRepository bonSortieRepository;
	private final FournisseurRepository fournisseurRepository;
	private final ProduitRepository produitRepository;
	private final StockService stockService;

	public BonLivraisonService(BonLivraisonRepository bonLivraisonRepository,
			BonSortieRepository bonSortieRepository, FournisseurRepository fournisseurRepository,
			ProduitRepository produitRepository, StockService stockService) {
		this.bonLivraisonRepository = bonLivraisonRepository;
		this.bonSortieRepository = bonSortieRepository;
		this.fournisseurRepository = fournisseurRepository;
		this.produitRepository = produitRepository;
		this.stockService = stockService;
	}

	@Transactional(readOnly = true)
	public List<BonLivraison> lister(StatutDocument statut) {
		return statut == null ? bonLivraisonRepository.findAllWithDetails()
				: bonLivraisonRepository.findByStatutWithDetails(statut);
	}

	@Transactional(readOnly = true)
	public long compter(StatutDocument statut) {
		return bonLivraisonRepository.countByStatut(statut);
	}

	@Transactional(readOnly = true)
	public BonLivraison parId(Long id) {
		return bonLivraisonRepository.findByIdWithDetails(id)
				.orElseThrow(() -> new MetierException("Bon de livraison introuvable."));
	}

	@Transactional
	public BonLivraison creer(String reference, Long fournisseurId, LocalDate date, String commentaire,
			List<LigneSaisie> lignes) {
		LocalDate dateDocument = date == null ? LocalDate.now() : date;
		BonLivraison bon = new BonLivraison();
		bon.setReference(verifierOuGenererReference(reference, dateDocument, null));
		bon.setDate(dateDocument);
		bon.setFournisseur(trouverFournisseur(fournisseurId));
		bon.setCommentaire(verifierCommentaire(commentaire));
		for (LigneBonLivraison ligne : preparerLignes(lignes)) {
			bon.ajouterLigne(ligne);
		}
		return bonLivraisonRepository.save(bon);
	}

	@Transactional
	public BonLivraison modifier(Long id, String reference, Long fournisseurId, LocalDate date, String commentaire,
			List<LigneSaisie> lignes) {
		BonLivraison bon = brouillonVerrouille(id);
		List<LigneBonLivraison> nouvellesLignes = preparerLignes(lignes);
		LocalDate dateDocument = date == null ? bon.getDate() : date;
		bon.setReference(verifierOuGenererReference(reference == null || reference.isBlank()
				? bon.getReference() : reference, dateDocument, id));
		bon.setDate(dateDocument);
		bon.setFournisseur(trouverFournisseur(fournisseurId));
		bon.setCommentaire(verifierCommentaire(commentaire));
		remplacerLignes(bon, nouvellesLignes);
		return bonLivraisonRepository.save(bon);
	}

	@Transactional
	public BonLivraison ajouterLigne(Long id, Long produitId, Integer quantite, Double prixUnitaire) {
		BonLivraison bon = brouillonVerrouille(id);
		bon.ajouterLigne(creerLigne(produitId, quantite, prixUnitaire));
		return bonLivraisonRepository.save(bon);
	}

	@Transactional
	public BonLivraison retirerLigne(Long id, Long ligneId) {
		BonLivraison bon = brouillonVerrouille(id);
		LigneBonLivraison ligne = bon.getLignes().stream()
				.filter(item -> Objects.equals(item.getId(), ligneId))
				.findFirst().orElseThrow(() -> new MetierException("Ligne de livraison introuvable."));
		bon.retirerLigne(ligne);
		return bonLivraisonRepository.save(bon);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public BonLivraison valider(Long id) {
		BonLivraison bon = brouillonVerrouille(id);
		List<LigneBonLivraison> lignes = new ArrayList<>(bon.getLignes());
		if (lignes.isEmpty()) {
			throw new MetierException("Le bon de livraison doit contenir au moins une ligne avant validation.");
		}
		for (LigneBonLivraison ligne : lignes) {
			verifierLigne(ligne);
		}
		Map<Long, Produit> produitsVerrouilles = stockService.verrouillerProduits(lignes.stream()
				.map(ligne -> ligne.getProduit().getId()).toList());
		for (LigneBonLivraison ligne : lignes) {
			Produit produit = produitsVerrouilles.get(ligne.getProduit().getId());
			stockService.enregistrerMouvement(produit, TypeMouvement.ENTREE, ligne.getQuantite(), bon);
		}
		bon.setStatut(StatutDocument.VALIDÉ);
		return bonLivraisonRepository.save(bon);
	}

	@Transactional
	public BonLivraison annuler(Long id) {
		BonLivraison bon = brouillonVerrouille(id);
		bon.setStatut(StatutDocument.ANNULÉ);
		return bonLivraisonRepository.save(bon);
	}

	private BonLivraison brouillonVerrouille(Long id) {
		BonLivraison bon = bonLivraisonRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new MetierException("Bon de livraison introuvable."));
		if (bon.getStatut() != StatutDocument.BROUILLON) {
			throw new MetierException("Seuls les bons de livraison en brouillon peuvent être modifiés ou traités.");
		}
		bon.getLignes().size();
		return bon;
	}

	private Fournisseur trouverFournisseur(Long fournisseurId) {
		if (fournisseurId == null) {
			throw new MetierException("Le fournisseur est obligatoire pour un bon de livraison.");
		}
		return fournisseurRepository.findById(fournisseurId)
				.orElseThrow(() -> new MetierException("Fournisseur introuvable."));
	}

	private List<LigneBonLivraison> preparerLignes(List<LigneSaisie> lignes) {
		List<LigneBonLivraison> resultat = new ArrayList<>();
		if (lignes == null) {
			return resultat;
		}
		for (LigneSaisie ligne : lignes) {
			if (ligne == null) {
				throw new MetierException("Une ligne du bon de livraison est invalide.");
			}
			resultat.add(creerLigne(ligne.produitId(), ligne.quantite(), ligne.prixUnitaire()));
		}
		return resultat;
	}

	private LigneBonLivraison creerLigne(Long produitId, Integer quantite, Double prixUnitaire) {
		if (produitId == null) {
			throw new MetierException("Le produit de chaque ligne de livraison est obligatoire.");
		}
		Produit produit = produitRepository.findById(produitId)
				.orElseThrow(() -> new MetierException("Produit introuvable."));
		Double prix = prixUnitaire == null ? produit.getPrixUnitaire() : prixUnitaire;
		LigneBonLivraison ligne = new LigneBonLivraison(produit, quantite, prix);
		verifierLigne(ligne);
		return ligne;
	}

	private void verifierLigne(LigneBonLivraison ligne) {
		if (ligne.getProduit() == null) {
			throw new MetierException("Le produit de chaque ligne de livraison est obligatoire.");
		}
		if (ligne.getQuantite() == null || ligne.getQuantite() <= 0) {
			throw new MetierException("La quantité de chaque ligne de livraison doit être supérieure à zéro.");
		}
		if (ligne.getPrixUnitaire() == null || !Double.isFinite(ligne.getPrixUnitaire())
				|| ligne.getPrixUnitaire() < 0) {
			throw new MetierException("Le prix unitaire de livraison doit être positif ou nul.");
		}
	}

	private String verifierCommentaire(String commentaire) {
		if (commentaire != null && commentaire.length() > 255) {
			throw new MetierException("Le commentaire ne peut pas dépasser 255 caractères.");
		}
		return commentaire;
	}

	private void remplacerLignes(BonLivraison bon, List<LigneBonLivraison> nouvellesLignes) {
		for (LigneBonLivraison ligne : new ArrayList<>(bon.getLignes())) {
			bon.retirerLigne(ligne);
		}
		for (LigneBonLivraison ligne : nouvellesLignes) {
			bon.ajouterLigne(ligne);
		}
	}

	private String verifierOuGenererReference(String reference, LocalDate date, Long idExistant) {
		if (reference == null || reference.isBlank()) {
			for (int tentative = 0; tentative < 5; tentative++) {
				String generee = "BL-" + date.format(REFERENCE_DATE) + "-"
						+ UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
				if (!referenceUtilisee(generee, idExistant)) {
					return generee;
				}
			}
			throw new MetierException("Impossible de générer une référence unique pour le bon de livraison.");
		}
		String normalisee = reference.trim();
		if (normalisee.length() > 40) {
			throw new MetierException("La référence ne peut pas dépasser 40 caractères.");
		}
		if (referenceUtilisee(normalisee, idExistant)) {
			throw new MetierException("Cette référence de document existe déjà.");
		}
		return normalisee;
	}

	private boolean referenceUtilisee(String reference, Long idExistant) {
		return bonSortieRepository.existsByReferenceIgnoreCase(reference)
				|| bonLivraisonRepository.findByReferenceIgnoreCase(reference)
						.filter(bon -> !Objects.equals(bon.getId(), idExistant)).isPresent();
	}

	public record LigneSaisie(Long produitId, Integer quantite, Double prixUnitaire) {
	}
}