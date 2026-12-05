package com.example.stock.repository;

import com.example.stock.domain.Mouvement;
import com.example.stock.domain.TypeMouvement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MouvementRepository extends JpaRepository<Mouvement, Long> {

	List<Mouvement> findTop10ByOrderByDateDesc();

	List<Mouvement> findByDocumentId(Long documentId);

	List<Mouvement> findByProduitId(Long produitId);

	boolean existsByProduitId(Long produitId);

	List<Mouvement> findByTypeOrderByDateDesc(TypeMouvement type);
}