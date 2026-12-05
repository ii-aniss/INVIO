package com.example.stock.service;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.BonSortie;
import com.example.stock.domain.Mouvement;
import com.example.stock.domain.MouvementStock;
import com.example.stock.domain.Produit;
import com.example.stock.domain.TypeMouvement;
import com.example.stock.repository.MouvementRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.ProduitRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
public class StockService {

	private final MouvementStockRepository mouvementStockRepository;
	private final ProduitRepository produitRepository;
	private final MouvementRepository legacyMouvementRepository;

	public StockService(MouvementStockRepository mouvementStockRepository, ProduitRepository produitRepository,
			MouvementRepository legacyMouvementRepository) {
		this.mouvementStockRepository = mouvementStockRepository;
		this.produitRepository = produitRepository;
		this.legacyMouvementRepository = legacyMouvementRepository;
	}

	@Transactional(readOnly = true)
	public long stockActuelLong(Long produitId) {
		return mouvementStockRepository.stockActuel(produitId, TypeMouvement.ENTREE);
	}

	@Transactional(readOnly = true)
	public int stockActuel(Long produitId) {
		return Math.toIntExact(stockActuelLong(produitId));
	}

	@Transactional(readOnly = true)
	public int stockActuel(Produit produit) {
		return stockActuel(produit.getId());
	}

	@Transactional(readOnly = true)
	public boolean stockDisponible(Long produitId, int quantiteDemandee) {
		return stockActuelLong(produitId) >= quantiteDemandee;
	}

	@Transactional
	public Map<Long, Produit> verrouillerProduits(Collection<Long> produitIds) {
		Map<Long, Produit> produits = new LinkedHashMap<>();
		for (Long produitId : new TreeSet<>(produitIds)) {
			Produit produit = produitRepository.findByIdForUpdate(produitId)
					.orElseThrow(() -> new MetierException("Produit introuvable."));
			produits.put(produitId, produit);
		}
		return produits;
	}

	public void verifierStockDisponible(Produit produit, long quantiteDemandee) {
		long disponible = stockActuelLong(produit.getId());
		if (disponible < quantiteDemandee) {
			throw new StockInsuffisantException(produit.getCode(), disponible, quantiteDemandee);
		}
	}

	@Transactional
	public MouvementStock enregistrerMouvement(Produit produit, TypeMouvement type, int quantite,
			BonLivraison bonLivraison) {
		return mouvementStockRepository.save(new MouvementStock(produit, type, quantite, bonLivraison));
	}

	@Transactional
	public MouvementStock enregistrerMouvement(Produit produit, TypeMouvement type, int quantite,
			BonSortie bonSortie) {
		return mouvementStockRepository.save(new MouvementStock(produit, type, quantite, bonSortie));
	}

	@Transactional(readOnly = true)
	public List<MouvementStock> derniersMouvementsStock() {
		return mouvementStockRepository.findRecent(PageRequest.of(0, 10));
	}

	@Transactional(readOnly = true)
	public List<MouvementStock> historiqueProduit(Long produitId) {
		return mouvementStockRepository.findByProduitIdWithDetails(produitId);
	}

	@Transactional(readOnly = true)
	public List<MouvementStock> mouvements(Long produitId) {
		return produitId == null ? derniersMouvementsStock() : historiqueProduit(produitId);
	}

	@Transactional(readOnly = true)
	public List<Mouvement> derniersMouvements() {
		return legacyMouvementRepository.findTop10ByOrderByDateDesc();
	}

	@Transactional
	public Mouvement enregistrerMouvement(Produit produit, TypeMouvement type, int quantite,
			com.example.stock.domain.Document document) {
		return legacyMouvementRepository.save(new Mouvement(produit, type, quantite, document));
	}
}