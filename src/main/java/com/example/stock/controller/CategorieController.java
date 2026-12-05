package com.example.stock.controller;

import com.example.stock.domain.Categorie;
import com.example.stock.service.CategorieService;
import com.example.stock.service.MetierException;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categories")
public class CategorieController {

	private final CategorieService categorieService;

	public CategorieController(CategorieService categorieService) {
		this.categorieService = categorieService;
	}

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("categories", categorieService.lister());
		return "categories/liste";
	}

	@GetMapping("/nouveau")
	@PreAuthorize("hasRole('ADMIN')")
	public String nouveau(Model model) {
		model.addAttribute("categorie", new Categorie());
		return "categories/form";
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public String creer(@Valid @ModelAttribute("categorie") Categorie categorie, BindingResult bindingResult,
			RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			return "categories/form";
		}
		try {
			categorieService.creer(categorie);
			ra.addFlashAttribute("succes", "Catégorie créée.");
			return "redirect:/categories";
		} catch (MetierException e) {
			bindingResult.reject("global", e.getMessage());
			return "categories/form";
		}
	}

	@GetMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("categorie", categorieService.parId(id));
		return "categories/form";
	}

	@PostMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String mettreAJour(@PathVariable Long id, @Valid @ModelAttribute("categorie") Categorie categorie,
			BindingResult bindingResult, RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			categorie.setId(id);
			return "categories/form";
		}
		try {
			categorieService.modifier(id, categorie);
			ra.addFlashAttribute("succes", "Catégorie modifiée.");
			return "redirect:/categories";
		} catch (MetierException e) {
			categorie.setId(id);
			bindingResult.reject("global", e.getMessage());
			return "categories/form";
		}
	}

	@PostMapping("/{id}/supprimer")
	@PreAuthorize("hasRole('ADMIN')")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		try {
			categorieService.supprimer(id);
			ra.addFlashAttribute("succes", "Catégorie supprimée.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/categories";
	}
}