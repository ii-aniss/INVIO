package com.example.stock.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
public class Document {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 40)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TypeDocument type;

	@Column(nullable = false)
	private LocalDate date = LocalDate.now();

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "fournisseur_id")
	private Fournisseur fournisseur;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "service_beneficiaire_id")
	private ServiceBeneficiaire serviceBeneficiaire;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutDocumentLegacy statut = StatutDocumentLegacy.BROUILLON;

	@Column(length = 255)
	private String commentaire;

	@OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<LigneDocument> lignes = new ArrayList<>();

	public Document(String reference, TypeDocument type) {
		this.reference = reference;
		this.type = type;
	}
}