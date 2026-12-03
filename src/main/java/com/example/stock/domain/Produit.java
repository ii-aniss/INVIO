package com.example.stock.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "produits")
@Getter
@Setter
@NoArgsConstructor
public class Produit {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 50)
	private String code;

	@Column(nullable = false, length = 150)
	private String designation;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "categorie_id", nullable = false)
	private Categorie categorie;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "unite_id", nullable = false)
	private Unite unite;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "fournisseur_id")
	private Fournisseur fournisseur;

	@Column(nullable = false)
	private Double prixUnitaire = 0.0;

	@Column(nullable = false)
	private Integer seuilAlerte = 0;

	@OneToMany(mappedBy = "produit", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<LigneDocument> lignes = new ArrayList<>();

	public Produit(String code, String designation) {
		this.code = code;
		this.designation = designation;
	}
}