package com.example.stock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "unites")
@Getter
@Setter
@NoArgsConstructor
public class Unite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "Le nom de l'unité est obligatoire.")
	@Size(max = 50, message = "Le nom de l'unité ne peut pas dépasser 50 caractères.")
	@Column(nullable = false, unique = true, length = 50)
	private String nom;

	public Unite(String nom) {
		this.nom = nom;
	}
}