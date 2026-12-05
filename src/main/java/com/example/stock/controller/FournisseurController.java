package com.example.stock.controller;

import com.example.stock.domain.Fournisseur;
import com.example.stock.service.FournisseurService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/fournisseurs")
public class FournisseurController {

	private final FournisseurService fournisseurService;

	public FournisseurController(FournisseurService fournisseurService) {
		this.fournisseurService = fournisseurService;
	}

	@GetMapping
	public String liste(@RequestParam(required = false) String recherche, Model model) {
		model.addAttribute("fournisseurs", fournisseurService.lister(recherche));
		model.addAttribute("recherche", recherche);
		return "fournisseurs/liste";
	}

	@GetMapping("/{id}")
	public String details(@PathVariable Long id, Model model) {
		model.addAttribute("fournisseur", fournisseurService.parId(id));
		return "fournisseurs/details";
	}

	@GetMapping("/nouveau")
	@PreAuthorize("hasRole('ADMIN')")
	public String nouveau(Model model) {
		model.addAttribute("fournisseur", new Fournisseur());
		return "fournisseurs/form";
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public String creer(@Valid @ModelAttribute("fournisseur") Fournisseur fournisseur,
			BindingResult bindingResult, RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			return "fournisseurs/form";
		}
		try {
			fournisseurService.creer(fournisseur);
			ra.addFlashAttribute("succes", "Fournisseur créé.");
			return "redirect:/fournisseurs";
		} catch (MetierException e) {
			bindingResult.reject("global", e.getMessage());
			return "fournisseurs/form";
		}
	}

	@GetMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("fournisseur", fournisseurService.parId(id));
		return "fournisseurs/form";
	}

	@PostMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String mettreAJour(@PathVariable Long id,
			@Valid @ModelAttribute("fournisseur") Fournisseur fournisseur,
			BindingResult bindingResult, RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			return "fournisseurs/form";
		}
		try {
			fournisseurService.modifier(id, fournisseur);
			ra.addFlashAttribute("succes", "Fournisseur modifié.");
			return "redirect:/fournisseurs";
		} catch (MetierException e) {
			bindingResult.reject("global", e.getMessage());
			return "fournisseurs/form";
		}
	}

	@PostMapping("/{id}/supprimer")
	@PreAuthorize("hasRole('ADMIN')")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		try {
			fournisseurService.supprimer(id);
			ra.addFlashAttribute("succes", "Fournisseur supprimé.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/fournisseurs";
	}
}