package com.example.stock.controller;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.BonSortie;
import com.example.stock.domain.MouvementStock;
import com.example.stock.domain.Produit;
import com.example.stock.domain.StatutDocument;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonSortieService;
import com.example.stock.service.CategorieService;
import com.example.stock.service.FournisseurService;
import com.example.stock.service.ProduitService;
import com.example.stock.service.ServiceBeneficiaireService;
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
	private final FournisseurService fournisseurService;
	private final ServiceBeneficiaireService serviceBeneficiaireService;
	private final CategorieService categorieService;
	private final BonLivraisonService bonLivraisonService;
	private final BonSortieService bonSortieService;
	private final StockService stockService;

	public DashboardController(ProduitService produitService, FournisseurService fournisseurService,
			ServiceBeneficiaireService serviceBeneficiaireService, CategorieService categorieService,
			BonLivraisonService bonLivraisonService, BonSortieService bonSortieService, StockService stockService) {
		this.produitService = produitService;
		this.fournisseurService = fournisseurService;
		this.serviceBeneficiaireService = serviceBeneficiaireService;
		this.categorieService = categorieService;
		this.bonLivraisonService = bonLivraisonService;
		this.bonSortieService = bonSortieService;
		this.stockService = stockService;
	}

	@GetMapping("/")
	public String dashboard(Model model) {
		List<Produit> produits = produitService.lister(null);
		Map<Long, Integer> stocks = produitService.stocksActuels(produits);

		List<Produit> lowStock = produitService.stockFaible();

		List<BonLivraison> draftBL = bonLivraisonService.lister(StatutDocument.BROUILLON);
		List<BonSortie> draftBS = bonSortieService.lister(StatutDocument.BROUILLON);

		List<MouvementStock> mouvements = stockService.derniersMouvementsStock();

		Map<String, Long> categories = new LinkedHashMap<>();
		for (var cat : categorieService.lister()) {
			categories.put(cat.getNom(), produits.stream()
					.filter(p -> p.getCategorie().getId().equals(cat.getId())).count());
		}

		model.addAttribute("produitsCount", produits.size());
		model.addAttribute("fournisseursCount", fournisseurService.compter());
		model.addAttribute("servicesCount", serviceBeneficiaireService.compter());
		model.addAttribute("blValides", bonLivraisonService.compter(StatutDocument.VALIDÉ));
		model.addAttribute("bsValides", bonSortieService.compter(StatutDocument.VALIDÉ));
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