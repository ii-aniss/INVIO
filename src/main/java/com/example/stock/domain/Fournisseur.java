package com.example.stock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "fournisseurs")
@Getter
@Setter
@NoArgsConstructor
public class Fournisseur {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "Le nom du fournisseur est obligatoire.")
	@Column(nullable = false, unique = true, length = 150)
	private String nom;

	@Column(length = 100)
	private String contact;

	@Column(length = 50)
	private String telephone;

	@Column(length = 150)
	@Email(message = "L'adresse email du fournisseur est invalide.")
	private String email;

	@Column(length = 255)
	private String adresse;

	@OneToMany(mappedBy = "fournisseur")
	private List<BonLivraison> bonsLivraison = new ArrayList<>();

	public Fournisseur(String nom) {
		this.nom = nom;
	}
}