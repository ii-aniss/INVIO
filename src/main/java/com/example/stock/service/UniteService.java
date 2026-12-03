package com.example.stock.service;

import com.example.stock.domain.Unite;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.UniteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UniteService {

	private final UniteRepository uniteRepository;
	private final ProduitRepository produitRepository;

	public UniteService(UniteRepository uniteRepository, ProduitRepository produitRepository) {
		this.uniteRepository = uniteRepository;
		this.produitRepository = produitRepository;
	}

	@Transactional(readOnly = true)
	public List<Unite> lister() {
		return uniteRepository.findAllByOrderByNomAsc();
	}

	@Transactional(readOnly = true)
	public Unite parId(Long id) {
		return uniteRepository.findById(id)
				.orElseThrow(() -> new MetierException("Unité introuvable."));
	}

	@Transactional
	public Unite creer(Unite unite) {
		String nom = unite.getNom() == null ? "" : unite.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom de l'unité est obligatoire.");
		}
		if (uniteRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Une unité porte déjà ce nom.");
		}
		unite.setNom(nom);
		return uniteRepository.save(unite);
	}

	@Transactional
	public Unite modifier(Long id, Unite unite) {
		Unite existant = parId(id);
		String nom = unite.getNom() == null ? "" : unite.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom de l'unité est obligatoire.");
		}
		if (!existant.getNom().equalsIgnoreCase(nom)
				&& uniteRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Une unité porte déjà ce nom.");
		}
		existant.setNom(nom);
		return uniteRepository.save(existant);
	}

	@Transactional
	public void supprimer(Long id) {
		Unite existant = parId(id);
		if (produitRepository.existsByUniteId(id)) {
			throw new MetierException("Cette unité est utilisée par des produits et ne peut pas être supprimée.");
		}
		uniteRepository.delete(existant);
	}
}