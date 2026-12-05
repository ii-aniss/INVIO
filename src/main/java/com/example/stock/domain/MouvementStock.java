package com.example.stock.domain;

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
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

@Entity
@Table(name = "mouvements_stock")
@Check(constraints = "quantite > 0 AND ((bon_livraison_id IS NOT NULL AND bon_sortie_id IS NULL AND type_mouvement = 'ENTREE') OR (bon_livraison_id IS NULL AND bon_sortie_id IS NOT NULL AND type_mouvement = 'SORTIE'))")
@Getter
@Setter
@NoArgsConstructor
public class MouvementStock {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull(message = "Le produit du mouvement est obligatoire.")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "produit_id", nullable = false)
	private Produit produit;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "type_mouvement", nullable = false, length = 10)
	private TypeMouvement type;

	@NotNull(message = "La quantité du mouvement est obligatoire.")
	@Positive(message = "La quantité du mouvement doit être supérieure à zéro.")
	@Column(nullable = false)
	private Integer quantite;

	@NotNull
	@Column(nullable = false)
	private LocalDateTime date = LocalDateTime.now();

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "bon_livraison_id")
	private BonLivraison bonLivraison;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "bon_sortie_id")
	private BonSortie bonSortie;

	public MouvementStock(Produit produit, TypeMouvement type, Integer quantite, BonLivraison bonLivraison) {
		this.produit = produit;
		this.type = type;
		this.quantite = quantite;
		this.bonLivraison = bonLivraison;
	}

	public MouvementStock(Produit produit, TypeMouvement type, Integer quantite, BonSortie bonSortie) {
		this.produit = produit;
		this.type = type;
		this.quantite = quantite;
		this.bonSortie = bonSortie;
	}

	public String getReferenceDocument() {
		if (bonLivraison != null) {
			return bonLivraison.getReference();
		}
		return bonSortie == null ? null : bonSortie.getReference();
	}

	public String getFournisseurOrigine() {
		return bonLivraison == null || bonLivraison.getFournisseur() == null
				? null : bonLivraison.getFournisseur().getNom();
	}

	public String getServiceBeneficiaireOrigine() {
		return bonSortie == null || bonSortie.getServiceBeneficiaire() == null
				? null : bonSortie.getServiceBeneficiaire().getNom();
	}
}