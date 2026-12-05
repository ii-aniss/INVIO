package com.example.stock.repository;

import com.example.stock.domain.MouvementStock;
import com.example.stock.domain.TypeMouvement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MouvementStockRepository extends JpaRepository<MouvementStock, Long> {

	@Query("select coalesce(sum(case when m.type = :entree then m.quantite else -m.quantite end), 0) "
			+ "from MouvementStock m where m.produit.id = :produitId")
	long stockActuel(@Param("produitId") Long produitId, @Param("entree") TypeMouvement entree);

	@Query("select m from MouvementStock m join fetch m.produit p left join fetch p.unite "
			+ "left join fetch m.bonLivraison bl left join fetch bl.fournisseur "
			+ "left join fetch m.bonSortie bs left join fetch bs.serviceBeneficiaire order by m.date desc")
	List<MouvementStock> findRecent(Pageable pageable);

	@Query("select m from MouvementStock m join fetch m.produit p left join fetch p.unite "
			+ "left join fetch m.bonLivraison bl left join fetch bl.fournisseur "
			+ "left join fetch m.bonSortie bs left join fetch bs.serviceBeneficiaire "
			+ "where p.id = :produitId order by m.date desc")
	List<MouvementStock> findByProduitIdWithDetails(@Param("produitId") Long produitId);

	@Query("select m from MouvementStock m join fetch m.produit left join fetch m.bonLivraison "
			+ "left join fetch m.bonSortie where m.bonLivraison.id = :bonLivraisonId")
	List<MouvementStock> findByBonLivraisonId(@Param("bonLivraisonId") Long bonLivraisonId);

	@Query("select m from MouvementStock m join fetch m.produit left join fetch m.bonLivraison "
			+ "left join fetch m.bonSortie where m.bonSortie.id = :bonSortieId")
	List<MouvementStock> findByBonSortieId(@Param("bonSortieId") Long bonSortieId);

	boolean existsByProduitId(Long produitId);
}