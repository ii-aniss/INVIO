package com.example.stock.controller;

import com.example.stock.domain.ServiceBeneficiaire;
import com.example.stock.service.MetierException;
import com.example.stock.service.ServiceBeneficiaireService;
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
@RequestMapping("/services")
public class ServiceBeneficiaireController {

	private final ServiceBeneficiaireService serviceBeneficiaireService;

	public ServiceBeneficiaireController(ServiceBeneficiaireService serviceBeneficiaireService) {
		this.serviceBeneficiaireService = serviceBeneficiaireService;
	}

	@GetMapping
	public String liste(@RequestParam(required = false) String recherche, Model model) {
		model.addAttribute("services", serviceBeneficiaireService.lister(recherche));
		model.addAttribute("recherche", recherche);
		return "services/liste";
	}

	@GetMapping("/nouveau")
	@PreAuthorize("hasRole('ADMIN')")
	public String nouveau(Model model) {
		model.addAttribute("service", new ServiceBeneficiaire());
		return "services/form";
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public String creer(@Valid @ModelAttribute("service") ServiceBeneficiaire service, BindingResult bindingResult,
			RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			return "services/form";
		}
		try {
			serviceBeneficiaireService.creer(service);
			ra.addFlashAttribute("succes", "Service créé.");
			return "redirect:/services";
		} catch (MetierException e) {
			bindingResult.reject("global", e.getMessage());
			return "services/form";
		}
	}

	@GetMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String modifier(@PathVariable Long id, Model model) {
		model.addAttribute("service", serviceBeneficiaireService.parId(id));
		return "services/form";
	}

	@PostMapping("/{id}/modifier")
	@PreAuthorize("hasRole('ADMIN')")
	public String mettreAJour(@PathVariable Long id,
			@Valid @ModelAttribute("service") ServiceBeneficiaire service, BindingResult bindingResult,
			RedirectAttributes ra) {
		if (bindingResult.hasErrors()) {
			service.setId(id);
			return "services/form";
		}
		try {
			serviceBeneficiaireService.modifier(id, service);
			ra.addFlashAttribute("succes", "Service modifié.");
			return "redirect:/services";
		} catch (MetierException e) {
			service.setId(id);
			bindingResult.reject("global", e.getMessage());
			return "services/form";
		}
	}

	@PostMapping("/{id}/supprimer")
	@PreAuthorize("hasRole('ADMIN')")
	public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
		try {
			serviceBeneficiaireService.supprimer(id);
			ra.addFlashAttribute("succes", "Service supprimé.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/services";
	}
}