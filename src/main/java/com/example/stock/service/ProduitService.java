package com.example.stock.service;

import com.example.stock.domain.Categorie;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.Produit;
import com.example.stock.domain.Unite;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.UniteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProduitService {

	private final ProduitRepository produitRepository;
	private final CategorieRepository categorieRepository;
	private final UniteRepository uniteRepository;
	private final FournisseurRepository fournisseurRepository;
	private final StockService stockService;

	public ProduitService(ProduitRepository produitRepository, CategorieRepository categorieRepository,
			UniteRepository uniteRepository, FournisseurRepository fournisseurRepository,
			StockService stockService) {
		this.produitRepository = produitRepository;
		this.categorieRepository = categorieRepository;
		this.uniteRepository = uniteRepository;
		this.fournisseurRepository = fournisseurRepository;
		this.stockService = stockService;
	}

	@Transactional(readOnly = true)
	public List<Produit> lister(String recherche) {
		if (recherche == null || recherche.isBlank()) {
			return produitRepository.findAllByOrderByDesignationAsc();
		}
		String r = recherche.trim();
		return produitRepository
				.findByDesignationContainingIgnoreCaseOrCodeContainingIgnoreCaseOrderByDesignationAsc(r, r);
	}

	@Transactional(readOnly = true)
	public Produit parId(Long id) {
		return produitRepository.findById(id)
				.orElseThrow(() -> new MetierException("Produit introuvable."));
	}

	@Transactional
	public Produit creer(Produit produit, Long categorieId, Long uniteId, Long fournisseurId) {
		String code = produit.getCode() == null ? "" : produit.getCode().trim();
		String designation = produit.getDesignation() == null ? "" : produit.getDesignation().trim();
		if (code.isEmpty() || designation.isEmpty()) {
			throw new MetierException("Le code et la désignation sont obligatoires.");
		}
		if (produitRepository.existsByCodeIgnoreCase(code)) {
			throw new MetierException("Un produit porte déjà ce code.");
		}
		Categorie categorie = categorieRepository.findById(categorieId)
				.orElseThrow(() -> new MetierException("Catégorie introuvable."));
		Unite unite = uniteRepository.findById(uniteId)
				.orElseThrow(() -> new MetierException("Unité introuvable."));
		Fournisseur fournisseur = null;
		if (fournisseurId != null) {
			fournisseur = fournisseurRepository.findById(fournisseurId)
					.orElseThrow(() -> new MetierException("Fournisseur introuvable."));
		}
		produit.setCode(code);
		produit.setDesignation(designation);
		produit.setCategorie(categorie);
		produit.setUnite(unite);
		produit.setFournisseur(fournisseur);
		if (produit.getPrixUnitaire() == null || produit.getPrixUnitaire() < 0) {
			produit.setPrixUnitaire(0.0);
		}
		if (produit.getSeuilAlerte() == null || produit.getSeuilAlerte() < 0) {
			produit.setSeuilAlerte(0);
		}
		return produitRepository.save(produit);
	}

	@Transactional
	public Produit modifier(Long id, Produit produit, Long categorieId, Long uniteId, Long fournisseurId) {
		Produit existant = parId(id);
		String code = produit.getCode() == null ? "" : produit.getCode().trim();
		String designation = produit.getDesignation() == null ? "" : produit.getDesignation().trim();
		if (code.isEmpty() || designation.isEmpty()) {
			throw new MetierException("Le code et la désignation sont obligatoires.");
		}
		if (!existant.getCode().equalsIgnoreCase(code)
				&& produitRepository.existsByCodeIgnoreCase(code)) {
			throw new MetierException("Un produit porte déjà ce code.");
		}
		Categorie categorie = categorieRepository.findById(categorieId)
				.orElseThrow(() -> new MetierException("Catégorie introuvable."));
		Unite unite = uniteRepository.findById(uniteId)
				.orElseThrow(() -> new MetierException("Unité introuvable."));
		Fournisseur fournisseur = null;
		if (fournisseurId != null) {
			fournisseur = fournisseurRepository.findById(fournisseurId)
					.orElseThrow(() -> new MetierException("Fournisseur introuvable."));
		}
		existant.setCode(code);
		existant.setDesignation(designation);
		existant.setCategorie(categorie);
		existant.setUnite(unite);
		existant.setFournisseur(fournisseur);
		existant.setPrixUnitaire(produit.getPrixUnitaire() == null || produit.getPrixUnitaire() < 0
				? 0.0 : produit.getPrixUnitaire());
		existant.setSeuilAlerte(produit.getSeuilAlerte() == null || produit.getSeuilAlerte() < 0
				? 0 : produit.getSeuilAlerte());
		return produitRepository.save(existant);
	}

	@Transactional
	public void supprimer(Long id) {
		Produit existant = parId(id);
		produitRepository.delete(existant);
	}

	@Transactional(readOnly = true)
	public List<Produit> stockFaible() {
		return produitRepository.findLowStock();
	}

	public int stockActuel(Produit produit) {
		return stockService.stockActuel(produit);
	}

	public Map<Long, Integer> stocksActuels(List<Produit> produits) {
		return produits.stream()
				.collect(Collectors.toMap(Produit::getId, p -> stockService.stockActuel(p.getId())));
	}

	public LibelleStock libelleStock(int stock, int seuil) {
		if (stock <= 0) {
			return LibelleStock.RUPTURE;
		}
		if (stock <= seuil) {
			return LibelleStock.FAIBLE;
		}
		return LibelleStock.NORMAL;
	}

	public enum LibelleStock {
		RUPTURE,
		FAIBLE,
		NORMAL
	}
}