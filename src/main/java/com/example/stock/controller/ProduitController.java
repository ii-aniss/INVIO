package com.example.stock.controller;

import com.example.stock.domain.Produit;
import com.example.stock.service.CategorieService;
import com.example.stock.service.FournisseurService;
import com.example.stock.service.MetierException;
import com.example.stock.service.ProduitService;
import com.example.stock.service.UniteService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/produits")
public class ProduitController {

	private final ProduitService produitService;
	private final CategorieService categorieService;
	private final UniteService uniteService;
	private final FournisseurService fournisseurService;

	public ProduitController(ProduitService produitService, CategorieService categorieService,
			UniteService uniteService, FournisseurService fournisseurService) {
		this.produitService = produitService;
		this.categorieService = categorieService;
		this.uniteService = uniteService;
		this.fournisseurService = fournisseurService;
	}

	@GetMapping
	public String liste(@RequestParam(required = false) String recherche, Model model) {
		model.addAttribute("produits", produitService.lister(recherche));
		model.addAttribute("recherche", recherche);
		model.addAttribute("stocks", produitService.stocksActuels(produitService.lister(recherche)));
		return "produits/liste";
	}

	@GetMapping("/nouveau")
	@PreAuthorize("hasRole('ADMIN')")
	public String nouveau(Model model) {
		model.addAttribute("produit", new Produit());
		chargerReferences(model, null, null);
		return "produits/form";
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public String creer(@Valid @ModelAttribute("produit") Produit produit, BindingResult bindingResult,
			@RequestParam(required = false) Long categorieId, @RequestParam(required = false) Long uniteId,
			@RequestParam(required = false) Long fournisseurId, Model model, RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			chargerReferences(model, categorieId, uniteId);
			return "produits/form";
		}
		try {
			produitService.creer(produit, categorieId, uniteId, fournisseurId);
			ra.addFlashAttribute("succes", "Produit créé.");
			return "redirect:/produits";
		} catch (MetierException e) {
			bindingResult.reject("global", e.getMessage());
			chargerReferences(model, categorieId, uniteId);
			return "produits/form";
		}
	}

	@GetMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String modifier(@PathVariable Long id, Model model) {
		Produit produit = produitService.parId(id);
		model.addAttribute("produit", produit);
		chargerReferences(model, produit.getCategorie().getId(), produit.getUnite().getId());
		return "produits/form";
	}

	@PostMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String mettreAJour(@PathVariable Long id, @Valid @ModelAttribute("produit") Produit produit,
			BindingResult bindingResult, @RequestParam(required = false) Long categorieId,
			@RequestParam(required = false) Long uniteId, @RequestParam(required = false) Long fournisseurId,
			Model model, RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			produit.setId(id);
			chargerReferences(model, categorieId, uniteId);
			return "produits/form";
		}
		try {
			produitService.modifier(id, produit, categorieId, uniteId, fournisseurId);
			ra.addFlashAttribute("succes", "Produit modifié.");
			return "redirect:/produits";
		} catch (MetierException e) {
			produit.setId(id);
			bindingResult.reject("global", e.getMessage());
			chargerReferences(model, categorieId, uniteId);
			return "produits/form";
		}
	}

	@PostMapping("/{id}/supprimer")
	@PreAuthorize("hasRole('ADMIN')")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		try {
			produitService.supprimer(id);
			ra.addFlashAttribute("succes", "Produit supprimé.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/produits";
	}

	private void chargerReferences(Model model, Long categorieId, Long uniteId) {
		model.addAttribute("categories", categorieService.lister());
		model.addAttribute("unites", uniteService.lister());
		model.addAttribute("fournisseurs", fournisseurService.lister(null));
		model.addAttribute("categorieId", categorieId);
		model.addAttribute("uniteId", uniteId);
	}
}