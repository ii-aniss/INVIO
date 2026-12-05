package com.example.stock.controller;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.StatutDocument;
import com.example.stock.service.BonLivraisonService;
import com.example.stock.service.BonLivraisonService.LigneSaisie;
import com.example.stock.service.FournisseurService;
import com.example.stock.service.MetierException;
import com.example.stock.service.ProduitService;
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
@RequestMapping("/bons-livraison")
@PreAuthorize("hasRole('ADMIN')")
public class BonLivraisonController {

	private final BonLivraisonService bonLivraisonService;
	private final FournisseurService fournisseurService;
	private final ProduitService produitService;

	public BonLivraisonController(BonLivraisonService bonLivraisonService, FournisseurService fournisseurService,
			ProduitService produitService) {
		this.bonLivraisonService = bonLivraisonService;
		this.fournisseurService = fournisseurService;
		this.produitService = produitService;
	}

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("documents", bonLivraisonService.lister(null));
		return "documents/bl-liste";
	}

	@GetMapping("/{id}")
	public String details(@PathVariable Long id, Model model, RedirectAttributes ra) {
		try {
			model.addAttribute("document", bonLivraisonService.parId(id));
			return "documents/bl-details";
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
			return "redirect:/bons-livraison";
		}
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		model.addAttribute("document", null);
		model.addAttribute("fournisseurs", fournisseurService.lister(null));
		model.addAttribute("produits", produitService.lister(null));
		model.addAttribute("date", LocalDate.now());
		return "documents/bl-form";
	}

	@PostMapping
	public String creer(@RequestParam(required = false) Long fournisseurId,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) String commentaire,
			@RequestParam(name = "produitId", required = false) List<Long> produitIds,
			@RequestParam(name = "quantite", required = false) List<Integer> quantites,
			@RequestParam(name = "prixUnitaire", required = false) List<Double> prixUnitaires,
			RedirectAttributes ra) {
		try {
			bonLivraisonService.creer(null, fournisseurId, date, commentaire,
					saisirLignes(produitIds, quantites, prixUnitaires));
			ra.addFlashAttribute("succes", "Bon de livraison créé en brouillon.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-livraison";
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
		BonLivraison doc;
		try {
			doc = bonLivraisonService.parId(id);
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
			return "redirect:/bons-livraison";
		}
		if (doc.getStatut() != StatutDocument.BROUILLON) {
			ra.addFlashAttribute("erreur", "Seuls les brouillons sont modifiables.");
			return "redirect:/bons-livraison";
		}
		model.addAttribute("document", doc);
		model.addAttribute("fournisseurs", fournisseurService.lister(null));
		model.addAttribute("produits", produitService.lister(null));
		return "documents/bl-form";
	}

	@PostMapping("/{id}/modifier")
	public String mettreAJour(@PathVariable Long id,
			@RequestParam(required = false) Long fournisseurId,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) String commentaire,
			@RequestParam(name = "produitId", required = false) List<Long> produitIds,
			@RequestParam(name = "quantite", required = false) List<Integer> quantites,
			@RequestParam(name = "prixUnitaire", required = false) List<Double> prixUnitaires,
			RedirectAttributes ra) {
		try {
			bonLivraisonService.modifier(id, null, fournisseurId, date, commentaire,
					saisirLignes(produitIds, quantites, prixUnitaires));
			ra.addFlashAttribute("succes", "Bon de livraison modifié.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-livraison";
	}

	@PostMapping("/{id}/valider")
	public String valider(@PathVariable Long id, RedirectAttributes ra) {
		try {
			bonLivraisonService.valider(id);
			ra.addFlashAttribute("succes", "Bon de livraison validé. Stock mis à jour.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-livraison";
	}

	@PostMapping("/{id}/annuler")
	public String annuler(@PathVariable Long id, RedirectAttributes ra) {
		try {
			bonLivraisonService.annuler(id);
			ra.addFlashAttribute("succes", "Bon de livraison annulé.");
		} catch (MetierException e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-livraison";
	}

	private List<LigneSaisie> saisirLignes(List<Long> produitIds, List<Integer> quantites,
			List<Double> prixUnitaires) {
		if (produitIds == null && quantites == null && prixUnitaires == null) {
			return List.of();
		}
		if (produitIds == null || quantites == null || produitIds.size() != quantites.size()
				|| (prixUnitaires != null && prixUnitaires.size() != produitIds.size())) {
			throw new MetierException("Les produits, quantités et prix des lignes sont incomplets.");
		}
		List<LigneSaisie> lignes = new java.util.ArrayList<>();
		for (int index = 0; index < produitIds.size(); index++) {
			Double prix = prixUnitaires == null ? null : prixUnitaires.get(index);
			lignes.add(new LigneSaisie(produitIds.get(index), quantites.get(index), prix));
		}
		return lignes;
	}
}