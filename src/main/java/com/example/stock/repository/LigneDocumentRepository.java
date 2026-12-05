package com.example.stock.repository;

import com.example.stock.domain.LigneDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LigneDocumentRepository extends JpaRepository<LigneDocument, Long> {

	boolean existsByProduitId(Long produitId);
}