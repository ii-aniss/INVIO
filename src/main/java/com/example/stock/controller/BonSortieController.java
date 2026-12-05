package com.example.stock.controller;

import com.example.stock.domain.BonSortie;
import com.example.stock.domain.StatutDocument;
import com.example.stock.service.BonSortieService;
import com.example.stock.service.BonSortieService.LigneSaisie;
import com.example.stock.service.MetierException;
import com.example.stock.service.ProduitService;
import com.example.stock.service.ServiceBeneficiaireService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/bons-sortie")
@PreAuthorize("hasRole('ADMIN')")
public class BonSortieController {

	private final BonSortieService bonSortieService;
	private final ServiceBeneficiaireService serviceBeneficiaireService;
	private final ProduitService produitService;

	public BonSortieController(BonSortieService bonSortieService,
			ServiceBeneficiaireService serviceBeneficiaireService, ProduitService produitService) {
		this.bonSortieService = bonSortieService;
		this.serviceBeneficiaireService = serviceBeneficiaireService;
		this.produitService = produitService;
	}

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("documents", bonSortieService.lister(null));
		return "documents/bs-liste";
	}

	@GetMapping("/{id}")
	public String details(@PathVariable Long id, Model model, RedirectAttributes ra) {
		try {
			model.addAttribute("document", bonSortieService.parId(id));
			return "documents/bs-details";
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
			return "redirect:/bons-sortie";
		}
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		model.addAttribute("document", null);
		model.addAttribute("services", serviceBeneficiaireService.lister(null));
		model.addAttribute("produits", produitService.lister(null));
		model.addAttribute("date", LocalDate.now());
		return "documents/bs-form";
	}

	@PostMapping
	public String creer(@RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) String commentaire,
			@RequestParam(name = "produitId", required = false) List<Long> produitIds,
			@RequestParam(name = "quantite", required = false) List<Integer> quantites,
			RedirectAttributes ra) {
		try {
			bonSortieService.creer(null, serviceId, date, commentaire, saisirLignes(produitIds, quantites));
			ra.addFlashAttribute("succes", "Bon de sortie créé en brouillon.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
		BonSortie doc;
		try {
			doc = bonSortieService.parId(id);
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
			return "redirect:/bons-sortie";
		}
		if (doc.getStatut() != StatutDocument.BROUILLON) {
			ra.addFlashAttribute("erreur", "Seuls les brouillons sont modifiables.");
			return "redirect:/bons-sortie";
		}
		model.addAttribute("document", doc);
		model.addAttribute("services", serviceBeneficiaireService.lister(null));
		model.addAttribute("produits", produitService.lister(null));
		return "documents/bs-form";
	}

	@PostMapping("/{id}/modifier")
	public String mettreAJour(@PathVariable Long id,
			@RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) String commentaire,
			@RequestParam(name = "produitId", required = false) List<Long> produitIds,
			@RequestParam(name = "quantite", required = false) List<Integer> quantites,
			RedirectAttributes ra) {
		try {
			bonSortieService.modifier(id, null, serviceId, date, commentaire, saisirLignes(produitIds, quantites));
			ra.addFlashAttribute("succes", "Bon de sortie modifié.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	@PostMapping("/{id}/valider")
	public String valider(@PathVariable Long id, RedirectAttributes ra) {
		try {
			bonSortieService.valider(id);
			ra.addFlashAttribute("succes", "Bon de sortie validé. Stock mis à jour.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	@PostMapping("/{id}/annuler")
	public String annuler(@PathVariable Long id, RedirectAttributes ra) {
		try {
			bonSortieService.annuler(id);
			ra.addFlashAttribute("succes", "Bon de sortie annulé.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	private List<LigneSaisie> saisirLignes(List<Long> produitIds, List<Integer> quantites) {
		if (produitIds == null && quantites == null) {
			return List.of();
		}
		if (produitIds == null || quantites == null || produitIds.size() != quantites.size()) {
			throw new MetierException("Les produits et les quantités des lignes sont incomplets.");
		}
		List<LigneSaisie> lignes = new java.util.ArrayList<>();
		for (int index = 0; index < produitIds.size(); index++) {
			lignes.add(new LigneSaisie(produitIds.get(index), quantites.get(index)));
		}
		return lignes;
	}
}