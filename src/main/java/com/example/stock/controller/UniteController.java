package com.example.stock.controller;

import com.example.stock.domain.Unite;
import com.example.stock.service.UniteService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/unites")
public class UniteController {

	private final UniteService uniteService;

	public UniteController(UniteService uniteService) {
		this.uniteService = uniteService;
	}

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("unites", uniteService.lister());
		return "unites/liste";
	}

	@GetMapping("/nouveau")
	@PreAuthorize("hasRole('ADMIN')")
	public String nouveau(Model model) {
		model.addAttribute("unite", new Unite());
		return "unites/form";
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public String creer(@ModelAttribute("unite") Unite unite, RedirectAttributes ra) {
		try {
			uniteService.creer(unite);
			ra.addFlashAttribute("succes", "Unité créée.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/unites";
	}

	@GetMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("unite", uniteService.parId(id));
		return "unites/form";
	}

	@PostMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String mettreAJour(@PathVariable Long id, @ModelAttribute("unite") Unite unite,
			RedirectAttributes ra) {
		try {
			uniteService.modifier(id, unite);
			ra.addFlashAttribute("succes", "Unité modifiée.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/unites";
	}

	@PostMapping("/{id}/supprimer")
	@PreAuthorize("hasRole('ADMIN')")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		try {
			uniteService.supprimer(id);
			ra.addFlashAttribute("succes", "Unité supprimée.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/unites";
	}
}