package com.example.stock.service;

import com.example.stock.domain.Mouvement;
import com.example.stock.domain.Produit;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.repository.MouvementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StockService {

	private final MouvementRepository mouvementRepository;

	public StockService(MouvementRepository mouvementRepository) {
		this.mouvementRepository = mouvementRepository;
	}

	@Transactional(readOnly = true)
	public int stockActuel(Long produitId) {
		return mouvementRepository.findByProduitId(produitId).stream()
				.mapToInt(m -> m.getType() == TypeMouvement.ENTREE ? m.getQuantite() : -m.getQuantite())
				.sum();
	}

	public int stockActuel(Produit produit) {
		return stockActuel(produit.getId());
	}

	public boolean stockDisponible(Long produitId, int quantiteDemandee) {
		return stockActuel(produitId) >= quantiteDemandee;
	}

	@Transactional
	public Mouvement enregistrerMouvement(Produit produit, TypeMouvement type, int quantite,
			com.example.stock.domain.Document document) {
		Mouvement m = new Mouvement(produit, type, quantite, document);
		return mouvementRepository.save(m);
	}

	@Transactional(readOnly = true)
	public List<Mouvement> derniersMouvements() {
		return mouvementRepository.findTop10ByOrderByDateDesc();
	}
}