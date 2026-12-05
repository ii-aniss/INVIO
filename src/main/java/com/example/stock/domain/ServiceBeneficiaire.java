package com.example.stock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "services_beneficiaires")
@Getter
@Setter
@NoArgsConstructor
public class ServiceBeneficiaire {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "Le nom du service bénéficiaire est obligatoire.")
	@Size(max = 150, message = "Le nom du service ne peut pas dépasser 150 caractères.")
	@Column(nullable = false, unique = true, length = 150)
	private String nom;

	@Size(max = 100, message = "Le nom du responsable ne peut pas dépasser 100 caractères.")
	@Column(length = 100)
	private String responsable;

	@Size(max = 50, message = "Le téléphone ne peut pas dépasser 50 caractères.")
	@Column(length = 50)
	private String telephone;

	@Size(max = 255, message = "La localisation ne peut pas dépasser 255 caractères.")
	@Column(length = 255)
	private String localisation;

	@OneToMany(mappedBy = "serviceBeneficiaire")
	private List<BonSortie> bonsSortie = new ArrayList<>();

	public ServiceBeneficiaire(String nom) {
		this.nom = nom;
	}
}