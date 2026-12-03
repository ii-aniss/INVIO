package com.example.stock.service;

import com.example.stock.domain.Fournisseur;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ProduitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FournisseurService {

	private final FournisseurRepository fournisseurRepository;
	private final ProduitRepository produitRepository;

	public FournisseurService(FournisseurRepository fournisseurRepository, ProduitRepository produitRepository) {
		this.fournisseurRepository = fournisseurRepository;
		this.produitRepository = produitRepository;
	}

	@Transactional(readOnly = true)
	public List<Fournisseur> lister(String recherche) {
		if (recherche == null || recherche.isBlank()) {
			return fournisseurRepository.findAllByOrderByNomAsc();
		}
		return fournisseurRepository.findByNomContainingIgnoreCaseOrderByNomAsc(recherche.trim());
	}

	@Transactional(readOnly = true)
	public Fournisseur parId(Long id) {
		return fournisseurRepository.findById(id)
				.orElseThrow(() -> new MetierException("Fournisseur introuvable."));
	}

	@Transactional
	public Fournisseur creer(Fournisseur fournisseur) {
		String nom = fournisseur.getNom() == null ? "" : fournisseur.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom du fournisseur est obligatoire.");
		}
		if (fournisseurRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Un fournisseur porte déjà ce nom.");
		}
		fournisseur.setNom(nom);
		return fournisseurRepository.save(fournisseur);
	}

	@Transactional
	public Fournisseur modifier(Long id, Fournisseur fournisseur) {
		Fournisseur existant = parId(id);
		String nom = fournisseur.getNom() == null ? "" : fournisseur.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom du fournisseur est obligatoire.");
		}
		if (!existant.getNom().equalsIgnoreCase(nom)
				&& fournisseurRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Un fournisseur porte déjà ce nom.");
		}
		existant.setNom(nom);
		existant.setContact(fournisseur.getContact());
		existant.setTelephone(fournisseur.getTelephone());
		existant.setEmail(fournisseur.getEmail());
		existant.setAdresse(fournisseur.getAdresse());
		return fournisseurRepository.save(existant);
	}

	@Transactional
	public void supprimer(Long id) {
		Fournisseur existant = parId(id);
		if (produitRepository.existsByFournisseurId(id)) {
			throw new MetierException("Ce fournisseur est associé à des produits et ne peut pas être supprimé.");
		}
		fournisseurRepository.delete(existant);
	}
}