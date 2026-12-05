package com.example.stock.repository;

import com.example.stock.domain.BonSortie;
import com.example.stock.domain.StatutDocument;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BonSortieRepository extends JpaRepository<BonSortie, Long> {

	Optional<BonSortie> findByReferenceIgnoreCase(String reference);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from BonSortie b where b.id = :id")
	Optional<BonSortie> findByIdForUpdate(@Param("id") Long id);

	@Query("select distinct b from BonSortie b left join fetch b.serviceBeneficiaire "
			+ "left join fetch b.lignes l left join fetch l.produit where b.id = :id")
	Optional<BonSortie> findByIdWithDetails(@Param("id") Long id);

	@Query("select distinct b from BonSortie b left join fetch b.serviceBeneficiaire "
			+ "left join fetch b.lignes l left join fetch l.produit "
			+ "order by b.date desc, b.reference desc")
	List<BonSortie> findAllWithDetails();

	@Query("select distinct b from BonSortie b left join fetch b.serviceBeneficiaire "
			+ "left join fetch b.lignes l left join fetch l.produit where b.statut = :statut "
			+ "order by b.date desc, b.reference desc")
	List<BonSortie> findByStatutWithDetails(@Param("statut") StatutDocument statut);

	boolean existsByReferenceIgnoreCase(String reference);

	boolean existsByServiceBeneficiaireId(Long serviceBeneficiaireId);

	List<BonSortie> findByStatutOrderByDateDescReferenceDesc(StatutDocument statut);

	List<BonSortie> findAllByOrderByDateDescReferenceDesc();

	long countByStatut(StatutDocument statut);
}