package com.example.stock.repository;

import com.example.stock.domain.Fournisseur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FournisseurRepository extends JpaRepository<Fournisseur, Long> {

	Optional<Fournisseur> findByNomIgnoreCase(String nom);

	boolean existsByNomIgnoreCase(String nom);

	List<Fournisseur> findByNomContainingIgnoreCaseOrderByNomAsc(String nom);

	List<Fournisseur> findAllByOrderByNomAsc();
}