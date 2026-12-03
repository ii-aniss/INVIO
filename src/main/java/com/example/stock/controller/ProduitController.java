package com.example.stock.controller;

import com.example.stock.domain.Produit;
import com.example.stock.repository.CategorieRepository;
import com.example.stock.repository.FournisseurRepository;
import com.example.stock.repository.UniteRepository;
import com.example.stock.service.ProduitService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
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
	private final CategorieRepository categorieRepository;
	private final UniteRepository uniteRepository;
	private final FournisseurRepository fournisseurRepository;

	public ProduitController(ProduitService produitService, CategorieRepository categorieRepository,
			UniteRepository uniteRepository, FournisseurRepository fournisseurRepository) {
		this.produitService = produitService;
		this.categorieRepository = categorieRepository;
		this.uniteRepository = uniteRepository;
		this.fournisseurRepository = fournisseurRepository;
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
		chargerReferences(model);
		return "produits/form";
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public String creer(@ModelAttribute("produit") Produit produit,
			@RequestParam Long categorieId, @RequestParam Long uniteId,
			@RequestParam(required = false) Long fournisseurId, RedirectAttributes ra) {
		try {
			produitService.creer(produit, categorieId, uniteId, fournisseurId);
			ra.addFlashAttribute("succes", "Produit créé.");
			return "redirect:/produits";
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
			return "redirect:/produits/nouveau";
		}
	}

	@GetMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("produit", produitService.parId(id));
		chargerReferences(model);
		return "produits/form";
	}

	@PostMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String mettreAJour(@PathVariable Long id, @ModelAttribute("produit") Produit produit,
			@RequestParam Long categorieId, @RequestParam Long uniteId,
			@RequestParam(required = false) Long fournisseurId, RedirectAttributes ra) {
		try {
			produitService.modifier(id, produit, categorieId, uniteId, fournisseurId);
			ra.addFlashAttribute("succes", "Produit modifié.");
			return "redirect:/produits";
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
			return "redirect:/produits/" + id + "/modifier";
		}
	}

	@PostMapping("/{id}/supprimer")
	@PreAuthorize("hasRole('ADMIN')")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		try {
			produitService.supprimer(id);
			ra.addFlashAttribute("succes", "Produit supprimé.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/produits";
	}

	private void chargerReferences(Model model) {
		model.addAttribute("categories", categorieRepository.findAllByOrderByNomAsc());
		model.addAttribute("unites", uniteRepository.findAllByOrderByNomAsc());
		model.addAttribute("fournisseurs", fournisseurRepository.findAllByOrderByNomAsc());
	}
}