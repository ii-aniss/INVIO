package com.example.stock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "services_beneficiaires")
@Getter
@Setter
@NoArgsConstructor
public class ServiceBeneficiaire {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 150)
	private String nom;

	@Column(length = 100)
	private String responsable;

	@Column(length = 50)
	private String telephone;

	@Column(length = 255)
	private String localisation;

	public ServiceBeneficiaire(String nom) {
		this.nom = nom;
	}
}