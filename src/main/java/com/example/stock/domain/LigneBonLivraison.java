package com.example.stock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "lignes_bon_livraison")
@Check(constraints = "quantite > 0 AND prix_unitaire >= 0")
@Getter
@Setter
@NoArgsConstructor
public class LigneBonLivraison {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "bon_livraison_id", nullable = false)
	private BonLivraison bonLivraison;

	@NotNull(message = "Le produit de la ligne est obligatoire.")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "produit_id", nullable = false)
	private Produit produit;

	@NotNull(message = "La quantité est obligatoire.")
	@Positive(message = "La quantité doit être supérieure à zéro.")
	@Column(nullable = false)
	private Integer quantite;

	@NotNull(message = "Le prix unitaire est obligatoire.")
	@DecimalMin(value = "0.0", message = "Le prix unitaire doit être positif ou nul.")
	@Column(name = "prix_unitaire", nullable = false)
	private Double prixUnitaire;

	public LigneBonLivraison(Produit produit, Integer quantite, Double prixUnitaire) {
		this.produit = produit;
		this.quantite = quantite;
		this.prixUnitaire = prixUnitaire;
	}
}