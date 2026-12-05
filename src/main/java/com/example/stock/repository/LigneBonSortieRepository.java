package com.example.stock.repository;

import com.example.stock.domain.LigneBonSortie;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LigneBonSortieRepository extends JpaRepository<LigneBonSortie, Long> {

	boolean existsByProduitId(Long produitId);
}