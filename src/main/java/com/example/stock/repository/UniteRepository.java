package com.example.stock.repository;

import com.example.stock.domain.Unite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UniteRepository extends JpaRepository<Unite, Long> {

	Optional<Unite> findByNomIgnoreCase(String nom);

	boolean existsByNomIgnoreCase(String nom);

	List<Unite> findAllByOrderByNomAsc();
}