package com.example.stock.repository;

import com.example.stock.domain.Categorie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategorieRepository extends JpaRepository<Categorie, Long> {

	Optional<Categorie> findByNomIgnoreCase(String nom);

	boolean existsByNomIgnoreCase(String nom);

	List<Categorie> findAllByOrderByNomAsc();
}