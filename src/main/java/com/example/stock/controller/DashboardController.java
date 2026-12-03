package com.example.stock.controller;

import com.example.stock.domain.Document;
import com.example.stock.domain.Mouvement;
import com.example.stock.domain.Produit;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.TypeDocument;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.service.DocumentService;
import com.example.stock.service.ProduitService;
import com.example.stock.service.StockService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
public class DashboardController {

	private final ProduitService produitService;
	private final FournisseurRepository fournisseurRepository;
	private final ServiceBeneficiaireRepository serviceBeneficiaireRepository;
	private final CategorieRepository categorieRepository;
	private final DocumentService documentService;
	private final StockService stockService;

	public DashboardController(ProduitService produitService, FournisseurRepository fournisseurRepository,
			ServiceBeneficiaireRepository serviceBeneficiaireRepository,
			CategorieRepository categorieRepository, DocumentService documentService,
			StockService stockService) {
		this.produitService = produitService;
		this.fournisseurRepository = fournisseurRepository;
		this.serviceBeneficiaireRepository = serviceBeneficiaireRepository;
		this.categorieRepository = categorieRepository;
		this.documentService = documentService;
		this.stockService = stockService;
	}

	@GetMapping("/")
	public String dashboard(Model model) {
		List<Produit> produits = produitService.lister(null);
		Map<Long, Integer> stocks = produitService.stocksActuels(produits);

		List<Produit> lowStock = produitService.stockFaible();

		List<Document> draftBL = documentService.lister(TypeDocument.BL, StatutDocument.BROUILLON);
		List<Document> draftBS = documentService.lister(TypeDocument.BS, StatutDocument.BROUILLON);

		List<Mouvement> mouvements = stockService.derniersMouvements();

		Map<String, Long> categories = new LinkedHashMap<>();
		for (var cat : categorieRepository.findAllByOrderByNomAsc()) {
			categories.put(cat.getNom(), produitService.lister(null).stream()
					.filter(p -> p.getCategorie().getId().equals(cat.getId())).count());
		}

		model.addAttribute("produitsCount", produits.size());
		model.addAttribute("fournisseursCount", fournisseurRepository.count());
		model.addAttribute("servicesCount", serviceBeneficiaireRepository.count());
		model.addAttribute("blValides", documentService.compterValides(TypeDocument.BL));
		model.addAttribute("bsValides", documentService.compterValides(TypeDocument.BS));
		model.addAttribute("lowStock", lowStock);
		model.addAttribute("stocks", stocks);
		model.addAttribute("draftBL", draftBL);
		model.addAttribute("draftBS", draftBS);
		model.addAttribute("mouvements", mouvements);
		model.addAttribute("categories", categories);
		model.addAttribute("today", LocalDate.now().format(
				DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRANCE)));

		return "dashboard/index";
	}
}