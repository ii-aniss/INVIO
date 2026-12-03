package com.example.stock.controller;

import com.example.stock.service.ProduitService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {

	private final ProduitService produitService;

	public GlobalModelAdvice(ProduitService produitService) {
		this.produitService = produitService;
	}

	@ModelAttribute("alertesCount")
	public int alertesCount() {
		return produitService.stockFaible().size();
	}
}