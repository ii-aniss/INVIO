package com.example.stock.config;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.BonSortie;
import com.example.stock.domain.Document;
import com.example.stock.domain.LigneBonLivraison;
import com.example.stock.domain.LigneBonSortie;
import com.example.stock.domain.LigneDocument;
import com.example.stock.domain.Mouvement;
import com.example.stock.domain.MouvementStock;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.StatutDocumentLegacy;
import com.example.stock.domain.TypeDocument;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.repository.BonLivraisonRepository;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.DocumentRepository;
import com.example.stock.repository.MouvementRepository;
import com.example.stock.repository.MouvementStockRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Order(0)
public class DocumentModelMigration implements ApplicationRunner {

	private final DocumentRepository documentRepository;
	private final MouvementRepository mouvementRepository;
	private final BonLivraisonRepository bonLivraisonRepository;
	private final BonSortieRepository bonSortieRepository;
	private final MouvementStockRepository mouvementStockRepository;

	public DocumentModelMigration(DocumentRepository documentRepository, MouvementRepository mouvementRepository,
			BonLivraisonRepository bonLivraisonRepository, BonSortieRepository bonSortieRepository,
			MouvementStockRepository mouvementStockRepository) {
		this.documentRepository = documentRepository;
		this.mouvementRepository = mouvementRepository;
		this.bonLivraisonRepository = bonLivraisonRepository;
		this.bonSortieRepository = bonSortieRepository;
		this.mouvementStockRepository = mouvementStockRepository;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (bonLivraisonRepository.count() > 0 || bonSortieRepository.count() > 0
				|| mouvementStockRepository.count() > 0) {
			return;
		}

		List<Document> anciensDocuments = documentRepository.findAll();
		if (anciensDocuments.isEmpty()) {
			return;
		}

		Map<Long, BonLivraison> livraisons = new HashMap<>();
		Map<Long, BonSortie> sorties = new HashMap<>();
		for (Document ancien : anciensDocuments) {
			if (ancien.getType() == TypeDocument.BL) {
				BonLivraison livraison = new BonLivraison();
				livraison.setReference(ancien.getReference());
				livraison.setDate(ancien.getDate());
				livraison.setFournisseur(ancien.getFournisseur());
				livraison.setStatut(convertirStatut(ancien.getStatut()));
				livraison.setCommentaire(ancien.getCommentaire());
				for (LigneDocument ancienneLigne : ancien.getLignes()) {
					livraison.ajouterLigne(new LigneBonLivraison(ancienneLigne.getProduit(),
							ancienneLigne.getQuantite(), ancienneLigne.getPrixUnitaire()));
				}
				livraisons.put(ancien.getId(), bonLivraisonRepository.save(livraison));
			} else if (ancien.getType() == TypeDocument.BS) {
				BonSortie sortie = new BonSortie();
				sortie.setReference(ancien.getReference());
				sortie.setDate(ancien.getDate());
				sortie.setServiceBeneficiaire(ancien.getServiceBeneficiaire());
				sortie.setStatut(convertirStatut(ancien.getStatut()));
				sortie.setCommentaire(ancien.getCommentaire());
				for (LigneDocument ancienneLigne : ancien.getLignes()) {
					sortie.ajouterLigne(new LigneBonSortie(ancienneLigne.getProduit(), ancienneLigne.getQuantite()));
				}
				sorties.put(ancien.getId(), bonSortieRepository.save(sortie));
			} else {
				throw new IllegalStateException("Type de document historique inconnu : " + ancien.getType());
			}
		}

		for (Mouvement ancien : mouvementRepository.findAll()) {
			Document source = ancien.getDocument();
			if (source.getType() == TypeDocument.BL) {
				BonLivraison livraison = livraisons.get(source.getId());
				if (livraison == null || ancien.getType() != TypeMouvement.ENTREE) {
					throw new IllegalStateException("Mouvement historique incompatible avec son bon de livraison.");
				}
				MouvementStock mouvement = new MouvementStock(ancien.getProduit(), ancien.getType(),
						ancien.getQuantite(), livraison);
				mouvement.setDate(ancien.getDate());
				mouvementStockRepository.save(mouvement);
			} else {
				BonSortie sortie = sorties.get(source.getId());
				if (sortie == null || ancien.getType() != TypeMouvement.SORTIE) {
					throw new IllegalStateException("Mouvement historique incompatible avec son bon de sortie.");
				}
				MouvementStock mouvement = new MouvementStock(ancien.getProduit(), ancien.getType(),
						ancien.getQuantite(), sortie);
				mouvement.setDate(ancien.getDate());
				mouvementStockRepository.save(mouvement);
			}
		}
	}

	private StatutDocument convertirStatut(StatutDocumentLegacy statut) {
		return switch (statut) {
			case BROUILLON -> StatutDocument.BROUILLON;
			case VALIDE -> StatutDocument.VALIDÉ;
			case ANNULE -> StatutDocument.ANNULÉ;
		};
	}
}