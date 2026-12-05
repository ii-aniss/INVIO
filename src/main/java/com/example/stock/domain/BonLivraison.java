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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bons_livraison")
@Getter
@Setter
@NoArgsConstructor
public class BonLivraison {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "La référence du bon de livraison est obligatoire.")
	@Size(max = 40, message = "La référence ne peut pas dépasser 40 caractères.")
	@Column(nullable = false, unique = true, length = 40)
	private String reference;

	@NotNull(message = "La date du bon de livraison est obligatoire.")
	@Column(nullable = false)
	private LocalDate date = LocalDate.now();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fournisseur_id", nullable = false)
	private Fournisseur fournisseur;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutDocument statut = StatutDocument.BROUILLON;

	@Size(max = 255, message = "Le commentaire ne peut pas dépasser 255 caractères.")
	@Column(length = 255)
	private String commentaire;

	@OneToMany(mappedBy = "bonLivraison", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<LigneBonLivraison> lignes = new ArrayList<>();

	@OneToMany(mappedBy = "bonLivraison")
	private List<MouvementStock> mouvements = new ArrayList<>();

	public void ajouterLigne(LigneBonLivraison ligne) {
		lignes.add(ligne);
		ligne.setBonLivraison(this);
	}

	public void retirerLigne(LigneBonLivraison ligne) {
		if (lignes.remove(ligne)) {
			ligne.setBonLivraison(null);
		}
	}
}