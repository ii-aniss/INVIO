package com.example.stock.repository;

import com.example.stock.domain.Produit;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProduitRepository extends JpaRepository<Produit, Long> {

	Optional<Produit> findByCodeIgnoreCase(String code);

	boolean existsByCodeIgnoreCase(String code);

	List<Produit> findByDesignationContainingIgnoreCaseOrCodeContainingIgnoreCaseOrderByDesignationAsc(
			String designation, String code);

	List<Produit> findAllByOrderByDesignationAsc();

	List<Produit> findByCategorieId(Long categorieId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Produit p where p.id = :id")
	Optional<Produit> findByIdForUpdate(@Param("id") Long id);

	boolean existsByCategorieId(Long categorieId);

	boolean existsByUniteId(Long uniteId);

	boolean existsByFournisseurId(Long fournisseurId);

	@Query("select p from Produit p where p.seuilAlerte >= 0 and "
			+ "(select coalesce(sum(case when m.type = com.example.stock.domain.TypeMouvement.ENTREE "
			+ "then m.quantite else -m.quantite end), 0) from MouvementStock m where m.produit = p) <= p.seuilAlerte "
			+ "order by p.designation asc")
	List<Produit> findLowStock();
}