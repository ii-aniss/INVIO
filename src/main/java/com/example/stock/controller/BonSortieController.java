package com.example.stock.controller;

import com.example.stock.domain.Document;
import com.example.stock.domain.StatutDocument;
import com.example.stock.domain.TypeDocument;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.ServiceBeneficiaireRepository;
import com.example.stock.service.DocumentService;
import com.example.stock.service.DocumentService.LigneSaisie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/bons-sortie")
public class BonSortieController {

	private final DocumentService documentService;
	private final ServiceBeneficiaireRepository serviceBeneficiaireRepository;
	private final ProduitRepository produitRepository;

	public BonSortieController(DocumentService documentService,
			ServiceBeneficiaireRepository serviceBeneficiaireRepository,
			ProduitRepository produitRepository) {
		this.documentService = documentService;
		this.serviceBeneficiaireRepository = serviceBeneficiaireRepository;
		this.produitRepository = produitRepository;
	}

	@GetMapping
	public String liste(Model model) {
		model.addAttribute("documents", documentService.lister(TypeDocument.BS, null));
		return "documents/bs-liste";
	}

	@GetMapping("/nouveau")
	public String nouveau(Model model) {
		model.addAttribute("services", serviceBeneficiaireRepository.findAllByOrderByNomAsc());
		model.addAttribute("produits", produitRepository.findAllByOrderByDesignationAsc());
		model.addAttribute("date", LocalDate.now());
		return "documents/bs-form";
	}

	@PostMapping
	public String creer(@RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) String commentaire,
			@RequestParam("produitId") List<Long> produitIds,
			@RequestParam("quantite") List<Integer> quantites,
			RedirectAttributes ra) {
		try {
			List<LigneSaisie> lignes = new ArrayList<>();
			for (int i = 0; i < produitIds.size(); i++) {
				lignes.add(new LigneSaisie(produitIds.get(i), quantites.get(i)));
			}
			documentService.creer(TypeDocument.BS, null, serviceId, date, commentaire, lignes);
			ra.addFlashAttribute("succes", "Bon de sortie créé en brouillon.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	@GetMapping("/{id}/modifier")
	public String modifier(@PathVariable Long id, Model model) {
		Document doc = documentService.parId(id);
		if (doc.getStatut() != StatutDocument.BROUILLON) {
			throw new IllegalStateException("Seuls les brouillons sont modifiables.");
		}
		model.addAttribute("document", doc);
		model.addAttribute("services", serviceBeneficiaireRepository.findAllByOrderByNomAsc());
		model.addAttribute("produits", produitRepository.findAllByOrderByDesignationAsc());
		return "documents/bs-form";
	}

	@PostMapping("/{id}/modifier")
	public String mettreAJour(@PathVariable Long id,
			@RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) String commentaire,
			@RequestParam("produitId") List<Long> produitIds,
			@RequestParam("quantite") List<Integer> quantites,
			RedirectAttributes ra) {
		try {
			List<LigneSaisie> lignes = new ArrayList<>();
			for (int i = 0; i < produitIds.size(); i++) {
				lignes.add(new LigneSaisie(produitIds.get(i), quantites.get(i)));
			}
			documentService.modifier(id, null, serviceId, date, commentaire, lignes);
			ra.addFlashAttribute("succes", "Bon de sortie modifié.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	@PostMapping("/{id}/valider")
	public String valider(@PathVariable Long id, RedirectAttributes ra) {
		try {
			documentService.valider(id);
			ra.addFlashAttribute("succes", "Bon de sortie validé. Stock mis à jour.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}

	@PostMapping("/{id}/annuler")
	public String annuler(@PathVariable Long id, RedirectAttributes ra) {
		try {
			documentService.annuler(id);
			ra.addFlashAttribute("succes", "Bon de sortie annulé.");
		} catch (Exception e) {
			ra.addFlashAttribute("erreur", e.getMessage());
		}
		return "redirect:/bons-sortie";
	}
}