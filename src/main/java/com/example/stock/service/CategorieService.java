package com.example.stock.service;

import com.example.stock.domain.Categorie;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.ProduitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategorieService {

	private final CategorieRepository categorieRepository;
	private final ProduitRepository produitRepository;

	public CategorieService(CategorieRepository categorieRepository, ProduitRepository produitRepository) {
		this.categorieRepository = categorieRepository;
		this.produitRepository = produitRepository;
	}

	@Transactional(readOnly = true)
	public List<Categorie> lister() {
		return categorieRepository.findAllByOrderByNomAsc();
	}

	@Transactional(readOnly = true)
	public Categorie parId(Long id) {
		return categorieRepository.findById(id)
				.orElseThrow(() -> new MetierException("Catégorie introuvable."));
	}

	@Transactional
	public Categorie creer(Categorie categorie) {
		String nom = categorie.getNom() == null ? "" : categorie.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom de la catégorie est obligatoire.");
		}
		if (categorieRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Une catégorie porte déjà ce nom.");
		}
		categorie.setNom(nom);
		return categorieRepository.save(categorie);
	}

	@Transactional
	public Categorie modifier(Long id, Categorie categorie) {
		Categorie existant = parId(id);
		String nom = categorie.getNom() == null ? "" : categorie.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom de la catégorie est obligatoire.");
		}
		if (!existant.getNom().equalsIgnoreCase(nom)
				&& categorieRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Une catégorie porte déjà ce nom.");
		}
		existant.setNom(nom);
		return categorieRepository.save(existant);
	}

	@Transactional
	public void supprimer(Long id) {
		Categorie existant = parId(id);
		if (produitRepository.existsByCategorieId(id)) {
			throw new MetierException("Cette catégorie est utilisée par des produits et ne peut pas être supprimée.");
		}
		categorieRepository.delete(existant);
	}
}