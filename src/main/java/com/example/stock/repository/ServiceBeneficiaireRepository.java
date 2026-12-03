package com.example.stock.repository;

import com.example.stock.domain.ServiceBeneficiaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceBeneficiaireRepository extends JpaRepository<ServiceBeneficiaire, Long> {

	boolean existsByNomIgnoreCase(String nom);

	List<ServiceBeneficiaire> findByNomContainingIgnoreCaseOrderByNomAsc(String nom);

	List<ServiceBeneficiaire> findAllByOrderByNomAsc();
}