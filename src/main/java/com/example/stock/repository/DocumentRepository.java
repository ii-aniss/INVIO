package com.example.stock.repository;

import com.example.stock.domain.Document;
import com.example.stock.domain.StatutDocumentLegacy;
import com.example.stock.domain.TypeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

	Optional<Document> findByServiceBeneficiaireId(Long serviceBeneficiaireId);

	boolean existsByServiceBeneficiaireId(Long serviceBeneficiaireId);

	boolean existsByFournisseurId(Long fournisseurId);

	Optional<Document> findByReferenceIgnoreCase(String reference);

	boolean existsByReferenceIgnoreCase(String reference);

	List<Document> findByTypeAndStatutOrderByDateDescReferenceDesc(TypeDocument type, StatutDocumentLegacy statut);

	List<Document> findByTypeOrderByDateDescReferenceDesc(TypeDocument type);

	List<Document> findByStatutOrderByDateDescReferenceDesc(StatutDocumentLegacy statut);

	List<Document> findAllByOrderByDateDescReferenceDesc();

	long countByTypeAndStatut(TypeDocument type, StatutDocumentLegacy statut);
}