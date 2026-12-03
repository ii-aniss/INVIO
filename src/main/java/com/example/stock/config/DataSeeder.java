package com.example.stock.config;

import com.example.stock.domain.Categorie;
import com.example.stock.domain.Fournisseur;
import com.example.stock.domain.Role;
import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.domain.Unite;
import com.example.stock.domain.Utilisateur;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.repository.UniteRepository;
import com.example.stock.repository.UtilisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

	private final UtilisateurRepository utilisateurRepository;
	private final CategorieRepository categorieRepository;
	private final UniteRepository uniteRepository;
	private final FournisseurRepository fournisseurRepository;
	private final ServiceBeneficiaireRepository serviceBeneficiaireRepository;
	private final PasswordEncoder passwordEncoder;

	public DataSeeder(UtilisateurRepository utilisateurRepository, CategorieRepository categorieRepository,
			UniteRepository uniteRepository, FournisseurRepository fournisseurRepository,
			ServiceBeneficiaireRepository serviceBeneficiaireRepository, PasswordEncoder passwordEncoder) {
		this.utilisateurRepository = utilisateurRepository;
		this.categorieRepository = categorieRepository;
		this.uniteRepository = uniteRepository;
		this.fournisseurRepository = fournisseurRepository;
		this.serviceBeneficiaireRepository = serviceBeneficiaireRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		if (utilisateurRepository.count() == 0) {
			utilisateurRepository.save(new Utilisateur("admin",
					passwordEncoder.encode("admin123"), Role.ADMIN));
			utilisateurRepository.save(new Utilisateur("user",
					passwordEncoder.encode("user123"), Role.USER));
		}
		if (categorieRepository.count() == 0) {
			categorieRepository.save(new Categorie("Informatique"));
			categorieRepository.save(new Categorie("Bureautique"));
			categorieRepository.save(new Categorie("Consommables"));
			categorieRepository.save(new Categorie("Mobilier"));
		}
		if (uniteRepository.count() == 0) {
			uniteRepository.save(new Unite("Pièce"));
			uniteRepository.save(new Unite("Boîte"));
			uniteRepository.save(new Unite("Carton"));
			uniteRepository.save(new Unite("Rame"));
			uniteRepository.save(new Unite("Litre"));
		}
		if (fournisseurRepository.count() == 0) {
			fournisseurRepository.save(new Fournisseur("Alpha Distribution"));
			fournisseurRepository.save(new Fournisseur("Beta Supplies"));
			fournisseurRepository.save(new Fournisseur("Gamma Logistics"));
		}
		if (serviceBeneficiaireRepository.count() == 0) {
			serviceBeneficiaireRepository.save(new ServiceBeneficiaire("Service Informatique"));
			serviceBeneficiaireRepository.save(new ServiceBeneficiaire("Service Comptabilité"));
			serviceBeneficiaireRepository.save(new ServiceBeneficiaire("Service Ressources Humaines"));
		}
	}
}