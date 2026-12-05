package com.example.stock.service;

import com.example.stock.domain.BonSortie;
import com.example.stock.domain.LigneBonSortie;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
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
import java.util.TreeMap;
import java.util.UUID;

@Service
public class BonSortieService {

	private static final DateTimeFormatter REFERENCE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.FRANCE);

	private final BonSortieRepository bonSortieRepository;
	private final BonLivraisonRepository bonLivraisonRepository;
	private final ServiceBeneficiaireRepository serviceBeneficiaireRepository;
	private final ProduitRepository produitRepository;
	private final StockService stockService;

	public BonSortieService(BonSortieRepository bonSortieRepository, BonLivraisonRepository bonLivraisonRepository,
			ServiceBeneficiaireRepository serviceBeneficiaireRepository, ProduitRepository produitRepository,
			StockService stockService) {
		this.bonSortieRepository = bonSortieRepository;
		this.bonLivraisonRepository = bonLivraisonRepository;
		this.serviceBeneficiaireRepository = serviceBeneficiaireRepository;
		this.produitRepository = produitRepository;
		this.stockService = stockService;
	}

	@Transactional(readOnly = true)
	public List<BonSortie> lister(StatutDocument statut) {
		return statut == null ? bonSortieRepository.findAllWithDetails()
				: bonSortieRepository.findByStatutWithDetails(statut);
	}

	@Transactional(readOnly = true)
	public long compter(StatutDocument statut) {
		return bonSortieRepository.countByStatut(statut);
	}

	@Transactional(readOnly = true)
	public BonSortie parId(Long id) {
		return bonSortieRepository.findByIdWithDetails(id)
				.orElseThrow(() -> new MetierException("Bon de sortie introuvable."));
	}

	@Transactional
	public BonSortie creer(String reference, Long serviceBeneficiaireId, LocalDate date, String commentaire,
			List<LigneSaisie> lignes) {
		LocalDate dateDocument = date == null ? LocalDate.now() : date;
		BonSortie bon = new BonSortie();
		bon.setReference(verifierOuGenererReference(reference, dateDocument, null));
		bon.setDate(dateDocument);
		bon.setServiceBeneficiaire(trouverService(serviceBeneficiaireId));
		bon.setCommentaire(verifierCommentaire(commentaire));
		for (LigneBonSortie ligne : preparerLignes(lignes)) {
			bon.ajouterLigne(ligne);
		}
		return bonSortieRepository.save(bon);
	}

	@Transactional
	public BonSortie modifier(Long id, String reference, Long serviceBeneficiaireId, LocalDate date,
			String commentaire, List<LigneSaisie> lignes) {
		BonSortie bon = brouillonVerrouille(id);
		List<LigneBonSortie> nouvellesLignes = preparerLignes(lignes);
		LocalDate dateDocument = date == null ? bon.getDate() : date;
		bon.setReference(verifierOuGenererReference(reference == null || reference.isBlank()
				? bon.getReference() : reference, dateDocument, id));
		bon.setDate(dateDocument);
		bon.setServiceBeneficiaire(trouverService(serviceBeneficiaireId));
		bon.setCommentaire(verifierCommentaire(commentaire));
		remplacerLignes(bon, nouvellesLignes);
		return bonSortieRepository.save(bon);
	}

	@Transactional
	public BonSortie ajouterLigne(Long id, Long produitId, Integer quantite) {
		BonSortie bon = brouillonVerrouille(id);
		bon.ajouterLigne(creerLigne(produitId, quantite));
		return bonSortieRepository.save(bon);
	}

	@Transactional
	public BonSortie retirerLigne(Long id, Long ligneId) {
		BonSortie bon = brouillonVerrouille(id);
		LigneBonSortie ligne = bon.getLignes().stream()
				.filter(item -> Objects.equals(item.getId(), ligneId))
				.findFirst().orElseThrow(() -> new MetierException("Ligne de sortie introuvable."));
		bon.retirerLigne(ligne);
		return bonSortieRepository.save(bon);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public BonSortie valider(Long id) {
		BonSortie bon = brouillonVerrouille(id);
		List<LigneBonSortie> lignes = new ArrayList<>(bon.getLignes());
		if (lignes.isEmpty()) {
			throw new MetierException("Le bon de sortie doit contenir au moins une ligne avant validation.");
		}

		Map<Long, Long> quantitesParProduit = new TreeMap<>();
		for (LigneBonSortie ligne : lignes) {
			verifierLigne(ligne);
			try {
				quantitesParProduit.merge(ligne.getProduit().getId(), (long) ligne.getQuantite(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new MetierException("La quantité cumulée demandée dépasse la valeur autorisée.");
			}
		}

		Map<Long, Produit> produitsVerrouilles = stockService.verrouillerProduits(quantitesParProduit.keySet());
		for (Map.Entry<Long, Long> demande : quantitesParProduit.entrySet()) {
			stockService.verifierStockDisponible(produitsVerrouilles.get(demande.getKey()), demande.getValue());
		}
		for (LigneBonSortie ligne : lignes) {
			Produit produit = produitsVerrouilles.get(ligne.getProduit().getId());
			stockService.enregistrerMouvement(produit, TypeMouvement.SORTIE, ligne.getQuantite(), bon);
		}
		bon.setStatut(StatutDocument.VALIDÉ);
		return bonSortieRepository.save(bon);
	}

	@Transactional
	public BonSortie annuler(Long id) {
		BonSortie bon = brouillonVerrouille(id);
		bon.setStatut(StatutDocument.ANNULÉ);
		return bonSortieRepository.save(bon);
	}

	private BonSortie brouillonVerrouille(Long id) {
		BonSortie bon = bonSortieRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new MetierException("Bon de sortie introuvable."));
		if (bon.getStatut() != StatutDocument.BROUILLON) {
			throw new MetierException("Seuls les bons de sortie en brouillon peuvent être modifiés ou traités.");
		}
		bon.getLignes().size();
		return bon;
	}

	private ServiceBeneficiaire trouverService(Long serviceId) {
		if (serviceId == null) {
			throw new MetierException("Le service bénéficiaire est obligatoire pour un bon de sortie.");
		}
		return serviceBeneficiaireRepository.findById(serviceId)
				.orElseThrow(() -> new MetierException("Service bénéficiaire introuvable."));
	}

	private List<LigneBonSortie> preparerLignes(List<LigneSaisie> lignes) {
		List<LigneBonSortie> resultat = new ArrayList<>();
		if (lignes == null) {
			return resultat;
		}
		for (LigneSaisie ligne : lignes) {
			if (ligne == null) {
				throw new MetierException("Une ligne du bon de sortie est invalide.");
			}
			resultat.add(creerLigne(ligne.produitId(), ligne.quantite()));
		}
		return resultat;
	}

	private LigneBonSortie creerLigne(Long produitId, Integer quantite) {
		if (produitId == null) {
			throw new MetierException("Le produit de chaque ligne de sortie est obligatoire.");
		}
		Produit produit = produitRepository.findById(produitId)
				.orElseThrow(() -> new MetierException("Produit introuvable."));
		LigneBonSortie ligne = new LigneBonSortie(produit, quantite);
		verifierLigne(ligne);
		return ligne;
	}

	private void verifierLigne(LigneBonSortie ligne) {
		if (ligne.getProduit() == null) {
			throw new MetierException("Le produit de chaque ligne de sortie est obligatoire.");
		}
		if (ligne.getQuantite() == null || ligne.getQuantite() <= 0) {
			throw new MetierException("La quantité de chaque ligne de sortie doit être supérieure à zéro.");
		}
	}

	private String verifierCommentaire(String commentaire) {
		if (commentaire != null && commentaire.length() > 255) {
			throw new MetierException("Le commentaire ne peut pas dépasser 255 caractères.");
		}
		return commentaire;
	}

	private void remplacerLignes(BonSortie bon, List<LigneBonSortie> nouvellesLignes) {
		for (LigneBonSortie ligne : new ArrayList<>(bon.getLignes())) {
			bon.retirerLigne(ligne);
		}
		for (LigneBonSortie ligne : nouvellesLignes) {
			bon.ajouterLigne(ligne);
		}
	}

	private String verifierOuGenererReference(String reference, LocalDate date, Long idExistant) {
		if (reference == null || reference.isBlank()) {
			for (int tentative = 0; tentative < 5; tentative++) {
				String generee = "BS-" + date.format(REFERENCE_DATE) + "-"
						+ UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
				if (!referenceUtilisee(generee, idExistant)) {
					return generee;
				}
			}
			throw new MetierException("Impossible de générer une référence unique pour le bon de sortie.");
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
		return bonLivraisonRepository.existsByReferenceIgnoreCase(reference)
				|| bonSortieRepository.findByReferenceIgnoreCase(reference)
						.filter(bon -> !Objects.equals(bon.getId(), idExistant)).isPresent();
	}

	public record LigneSaisie(Long produitId, Integer quantite) {
	}
}