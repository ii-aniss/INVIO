package com.example.stock.service;

public class StockInsuffisantException extends MetierException {

	public StockInsuffisantException(String codeProduit, long disponible, long demande) {
		super("Stock insuffisant pour le produit " + codeProduit + " (disponible : " + disponible
				+ ", demandé : " + demande + ").");
	}
}