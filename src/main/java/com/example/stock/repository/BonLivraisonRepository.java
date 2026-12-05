package com.example.stock.repository;

import com.example.stock.domain.BonLivraison;
import com.example.stock.domain.StatutDocument;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BonLivraisonRepository extends JpaRepository<BonLivraison, Long> {

	Optional<BonLivraison> findByReferenceIgnoreCase(String reference);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from BonLivraison b where b.id = :id")
	Optional<BonLivraison> findByIdForUpdate(@Param("id") Long id);

	@Query("select distinct b from BonLivraison b left join fetch b.fournisseur "
			+ "left join fetch b.lignes l left join fetch l.produit where b.id = :id")
	Optional<BonLivraison> findByIdWithDetails(@Param("id") Long id);

	@Query("select distinct b from BonLivraison b left join fetch b.fournisseur "
			+ "left join fetch b.lignes l left join fetch l.produit "
			+ "order by b.date desc, b.reference desc")
	List<BonLivraison> findAllWithDetails();

	@Query("select distinct b from BonLivraison b left join fetch b.fournisseur "
			+ "left join fetch b.lignes l left join fetch l.produit where b.statut = :statut "
			+ "order by b.date desc, b.reference desc")
	List<BonLivraison> findByStatutWithDetails(@Param("statut") StatutDocument statut);

	boolean existsByReferenceIgnoreCase(String reference);

	boolean existsByFournisseurId(Long fournisseurId);

	List<BonLivraison> findByStatutOrderByDateDescReferenceDesc(StatutDocument statut);

	List<BonLivraison> findAllByOrderByDateDescReferenceDesc();

	long countByStatut(StatutDocument statut);
}