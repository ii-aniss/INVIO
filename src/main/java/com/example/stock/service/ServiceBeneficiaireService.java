package com.example.stock.service;

import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.repository.BonSortieRepository;
import com.example.stock.repository.DocumentRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServiceBeneficiaireService {

	private final ServiceBeneficiaireRepository serviceBeneficiaireRepository;
	private final BonSortieRepository bonSortieRepository;
	private final DocumentRepository documentRepository;

	public ServiceBeneficiaireService(ServiceBeneficiaireRepository serviceBeneficiaireRepository,
			BonSortieRepository bonSortieRepository, DocumentRepository documentRepository) {
		this.serviceBeneficiaireRepository = serviceBeneficiaireRepository;
		this.bonSortieRepository = bonSortieRepository;
		this.documentRepository = documentRepository;
	}

	@Transactional(readOnly = true)
	public List<ServiceBeneficiaire> lister(String recherche) {
		if (recherche == null || recherche.isBlank()) {
			return serviceBeneficiaireRepository.findAllByOrderByNomAsc();
		}
		return serviceBeneficiaireRepository.findByNomContainingIgnoreCaseOrderByNomAsc(recherche.trim());
	}

	@Transactional(readOnly = true)
	public long compter() {
		return serviceBeneficiaireRepository.count();
	}

	@Transactional(readOnly = true)
	public ServiceBeneficiaire parId(Long id) {
		return serviceBeneficiaireRepository.findById(id)
				.orElseThrow(() -> new MetierException("Service bénéficiaire introuvable."));
	}

	@Transactional
	public ServiceBeneficiaire creer(ServiceBeneficiaire service) {
		String nom = service.getNom() == null ? "" : service.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom du service est obligatoire.");
		}
		if (serviceBeneficiaireRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Un service porte déjà ce nom.");
		}
		service.setNom(nom);
		return serviceBeneficiaireRepository.save(service);
	}

	@Transactional
	public ServiceBeneficiaire modifier(Long id, ServiceBeneficiaire service) {
		ServiceBeneficiaire existant = parId(id);
		String nom = service.getNom() == null ? "" : service.getNom().trim();
		if (nom.isEmpty()) {
			throw new MetierException("Le nom du service est obligatoire.");
		}
		if (!existant.getNom().equalsIgnoreCase(nom)
				&& serviceBeneficiaireRepository.existsByNomIgnoreCase(nom)) {
			throw new MetierException("Un service porte déjà ce nom.");
		}
		existant.setNom(nom);
		existant.setResponsable(service.getResponsable());
		existant.setTelephone(service.getTelephone());
		existant.setLocalisation(service.getLocalisation());
		return serviceBeneficiaireRepository.save(existant);
	}

	@Transactional
	public void supprimer(Long id) {
		ServiceBeneficiaire existant = parId(id);
		if (documentRepository.existsByServiceBeneficiaireId(id) || bonSortieRepository.existsByServiceBeneficiaireId(id)) {
			throw new MetierException("Ce service est associé à des documents et ne peut pas être supprimé.");
		}
		serviceBeneficiaireRepository.delete(existant);
	}
}