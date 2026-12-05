package com.example.stock.service;

import com.example.stock.domain.Document;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.LigneDocument;
import com.example.stock.domain.Mouvement;
import com.example.stock.domain.Produit;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.StatutDocumentLegacy;
import com.example.stock.domain.TypeDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.repository.DocumentRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.MouvementRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class DocumentService {

	private static final DateTimeFormatter REF_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.FRANCE);

	private final DocumentRepository documentRepository;
	private final MouvementRepository mouvementRepository;
	private final ProduitRepository produitRepository;
	private final FournisseurRepository fournisseurRepository;
	private final ServiceBeneficiaireRepository serviceBeneficiaireRepository;
	private final StockService stockService;

	public DocumentService(DocumentRepository documentRepository, MouvementRepository mouvementRepository,
			ProduitRepository produitRepository, FournisseurRepository fournisseurRepository,
			ServiceBeneficiaireRepository serviceBeneficiaireRepository, StockService stockService) {
		this.documentRepository = documentRepository;
		this.mouvementRepository = mouvementRepository;
		this.produitRepository = produitRepository;
		this.fournisseurRepository = fournisseurRepository;
		this.serviceBeneficiaireRepository = serviceBeneficiaireRepository;
		this.stockService = stockService;
	}

	@Transactional(readOnly = true)
	public List<Document> lister(TypeDocument type, StatutDocumentLegacy statut) {
		if (type != null && statut != null) {
			return documentRepository.findByTypeAndStatutOrderByDateDescReferenceDesc(type, statut);
		}
		if (type != null) {
			return documentRepository.findByTypeOrderByDateDescReferenceDesc(type);
		}
		if (statut != null) {
			return documentRepository.findByStatutOrderByDateDescReferenceDesc(statut);
		}
		return documentRepository.findAllByOrderByDateDescReferenceDesc();
	}

	@Transactional(readOnly = true)
	public Document parId(Long id) {
		return documentRepository.findById(id)
				.orElseThrow(() -> new MetierException("Document introuvable."));
	}

	@Transactional
	public Document creer(TypeDocument type, Long fournisseurId, Long serviceId, LocalDate date,
			String commentaire, List<LigneSaisie> lignes) {
		if (lignes == null || lignes.isEmpty()) {
			throw new MetierException("Le document doit contenir au moins une ligne.");
		}
		Document doc = new Document(genererReference(type, date), type);
		doc.setDate(date == null ? LocalDate.now() : date);
		doc.setCommentaire(commentaire);
		if (type == TypeDocument.BL) {
			if (fournisseurId == null) {
				throw new MetierException("Le fournisseur est obligatoire pour un bon de livraison.");
			}
			Fournisseur f = fournisseurRepository.findById(fournisseurId)
					.orElseThrow(() -> new MetierException("Fournisseur introuvable."));
			doc.setFournisseur(f);
		} else {
			if (serviceId == null) {
				throw new MetierException("Le service bénéficiaire est obligatoire pour un bon de sortie.");
			}
			ServiceBeneficiaire s = serviceBeneficiaireRepository.findById(serviceId)
					.orElseThrow(() -> new MetierException("Service bénéficiaire introuvable."));
			doc.setServiceBeneficiaire(s);
		}
		Document saved = documentRepository.save(doc);
		for (LigneSaisie ls : lignes) {
			ajouterLigne(saved, ls.produitId(), ls.quantite());
		}
		return saved;
	}

	@Transactional
	public Document modifier(Long id, Long fournisseurId, Long serviceId, LocalDate date,
			String commentaire, List<LigneSaisie> lignes) {
		Document doc = parId(id);
		if (doc.getStatut() != StatutDocumentLegacy.BROUILLON) {
			throw new MetierException("Seuls les documents en brouillon peuvent être modifiés.");
		}
		if (lignes == null || lignes.isEmpty()) {
			throw new MetierException("Le document doit contenir au moins une ligne.");
		}
		if (doc.getType() == TypeDocument.BL) {
			if (fournisseurId == null) {
				throw new MetierException("Le fournisseur est obligatoire pour un bon de livraison.");
			}
			doc.setFournisseur(fournisseurRepository.findById(fournisseurId)
					.orElseThrow(() -> new MetierException("Fournisseur introuvable.")));
			doc.setServiceBeneficiaire(null);
		} else {
			if (serviceId == null) {
				throw new MetierException("Le service bénéficiaire est obligatoire pour un bon de sortie.");
			}
			doc.setServiceBeneficiaire(serviceBeneficiaireRepository.findById(serviceId)
					.orElseThrow(() -> new MetierException("Service bénéficiaire introuvable.")));
			doc.setFournisseur(null);
		}
		if (date != null) {
			doc.setDate(date);
		}
		doc.setCommentaire(commentaire);
		doc.getLignes().clear();
		for (LigneSaisie ls : lignes) {
			ajouterLigne(doc, ls.produitId(), ls.quantite());
		}
		return documentRepository.save(doc);
	}

	@Transactional
	public Document valider(Long id) {
		Document doc = parId(id);
		if (doc.getStatut() != StatutDocumentLegacy.BROUILLON) {
			throw new MetierException("Seul un document en brouillon peut être validé.");
		}
		if (doc.getLignes().isEmpty()) {
			throw new MetierException("Le document ne contient aucune ligne.");
		}
		TypeMouvement typeMouvement = doc.getType() == TypeDocument.BL ? TypeMouvement.ENTREE : TypeMouvement.SORTIE;
		List<Long> dejaMouvement = mouvementRepository.findByDocumentId(id).stream()
				.map(m -> m.getProduit().getId()).toList();

		for (LigneDocument ligne : doc.getLignes()) {
			Produit produit = ligne.getProduit();
			if (dejaMouvement.contains(produit.getId())) {
				continue;
			}
			if (typeMouvement == TypeMouvement.SORTIE) {
				int disponible = stockService.stockActuel(produit.getId());
				if (disponible < ligne.getQuantite()) {
					throw new MetierException("Stock insuffisant pour le produit " + produit.getCode()
							+ " (disponible : " + disponible + ", demandé : " + ligne.getQuantite() + ").");
				}
			}
			stockService.enregistrerMouvement(produit, typeMouvement, ligne.getQuantite(), doc);
		}
		doc.setStatut(StatutDocumentLegacy.VALIDE);
		return documentRepository.save(doc);
	}

	@Transactional
	public Document annuler(Long id) {
		Document doc = parId(id);
		if (doc.getStatut() == StatutDocumentLegacy.VALIDE) {
			throw new MetierException("Un document validé ne peut pas être annulé.");
		}
		if (doc.getStatut() == StatutDocumentLegacy.ANNULE) {
			throw new MetierException("Ce document est déjà annulé.");
		}
		doc.setStatut(StatutDocumentLegacy.ANNULE);
		return documentRepository.save(doc);
	}

	@Transactional(readOnly = true)
	public long compterValides(TypeDocument type) {
		return documentRepository.countByTypeAndStatut(type, StatutDocumentLegacy.VALIDE);
	}

	private void ajouterLigne(Document doc, Long produitId, Integer quantite) {
		if (produitId == null || quantite == null || quantite <= 0) {
			throw new MetierException("Chaque ligne doit référencer un produit et une quantité positive.");
		}
		Produit produit = produitRepository.findById(produitId)
				.orElseThrow(() -> new MetierException("Produit introuvable."));
		LigneDocument ligne = new LigneDocument(produit, quantite, produit.getPrixUnitaire());
		ligne.setDocument(doc);
		doc.getLignes().add(ligne);
	}

	private String genererReference(TypeDocument type, LocalDate date) {
		String prefixe = type == TypeDocument.BL ? "BL" : "BS";
		String base = prefixe + "-" + (date == null ? LocalDate.now() : date).format(REF_FORMAT);
		String ref = base + "-001";
		int compteur = 1;
		while (documentRepository.existsByReferenceIgnoreCase(ref)) {
			compteur++;
			ref = base + "-" + String.format("%03d", compteur);
		}
		return ref;
	}

	public record LigneSaisie(Long produitId, Integer quantite) {
	}

	public record LigneDetail(String code, String designation, Integer quantite, Double prixUnitaire,
			Double montant) {
	}

	public List<LigneDetail> lignesDetail(Document doc) {
		List<LigneDetail> res = new ArrayList<>();
		for (LigneDocument l : doc.getLignes()) {
			res.add(new LigneDetail(l.getProduit().getCode(), l.getProduit().getDesignation(),
					l.getQuantite(), l.getPrixUnitaire(), l.getMontant()));
		}
		return res;
	}
}