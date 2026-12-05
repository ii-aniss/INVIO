package com.example.stock.controller;

import com.example.stock.domain.Produit;
import com.example.stock.service.ProduitService;
import com.example.stock.service.StockService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/stock")
public class StockController {

	private final ProduitService produitService;
	private final StockService stockService;

	public StockController(ProduitService produitService, StockService stockService) {
		this.produitService = produitService;
		this.stockService = stockService;
	}

	@GetMapping
	public String etat(Model model) {
		List<Produit> produits = produitService.lister(null);
		Map<Long, Integer> stocks = produitService.stocksActuels(produits);
		model.addAttribute("produits", produits);
		model.addAttribute("stocks", stocks);
		return "stock/etat";
	}

	@GetMapping("/mouvements")
	public String mouvements(@RequestParam(required = false) Long produitId, Model model) {
		model.addAttribute("mouvements", stockService.mouvements(produitId));
		model.addAttribute("produits", produitService.lister(null));
		model.addAttribute("produitId", produitId);
		return "stock/mouvements";
	}

	@GetMapping("/alertes")
	public String alertes(Model model) {
		List<Produit> lowStock = produitService.stockFaible();
		Map<Long, Integer> stocks = produitService.stocksActuels(lowStock);
		model.addAttribute("produits", lowStock);
		model.addAttribute("stocks", stocks);
		return "stock/alertes";
	}
}