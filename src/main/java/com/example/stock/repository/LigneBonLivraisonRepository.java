package com.example.stock.repository;

import com.example.stock.domain.LigneBonLivraison;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LigneBonLivraisonRepository extends JpaRepository<LigneBonLivraison, Long> {

	boolean existsByProduitId(Long produitId);
}