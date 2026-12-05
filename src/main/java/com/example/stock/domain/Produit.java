package com.example.stock.domain;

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
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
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

	@NotBlank(message = "Le code du produit est obligatoire.")
	@Size(max = 50, message = "Le code ne peut pas dépasser 50 caractères.")
	@Column(nullable = false, unique = true, length = 50)
	private String code;

	@NotBlank(message = "La désignation du produit est obligatoire.")
	@Size(max = 150, message = "La désignation ne peut pas dépasser 150 caractères.")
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

	@NotNull(message = "Le prix unitaire est obligatoire.")
	@DecimalMin(value = "0.0", message = "Le prix unitaire doit être positif ou nul.")
	@Column(nullable = false)
	private Double prixUnitaire = 0.0;

	@NotNull(message = "Le seuil d'alerte est obligatoire.")
	@PositiveOrZero(message = "Le seuil d'alerte doit être positif ou nul.")
	@Column(nullable = false)
	private Integer seuilAlerte = 0;

	@OneToMany(mappedBy = "produit")
	private List<LigneDocument> lignes = new ArrayList<>();

	@OneToMany(mappedBy = "produit")
	private List<LigneBonLivraison> lignesBonLivraison = new ArrayList<>();

	@OneToMany(mappedBy = "produit")
	private List<LigneBonSortie> lignesBonSortie = new ArrayList<>();

	@OneToMany(mappedBy = "produit")
	private List<MouvementStock> mouvementsStock = new ArrayList<>();

	public Produit(String code, String designation) {
		this.code = code;
		this.designation = designation;
	}
}