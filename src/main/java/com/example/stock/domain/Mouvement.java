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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "mouvements")
@Getter
@Setter
@NoArgsConstructor
public class Mouvement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "produit_id", nullable = false)
	private Produit produit;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private TypeMouvement type;

	@Column(nullable = false)
	private Integer quantite;

	@Column(nullable = false)
	private LocalDateTime date = LocalDateTime.now();

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "document_id", nullable = false)
	private Document document;

	public Mouvement(Produit produit, TypeMouvement type, Integer quantite, Document document) {
		this.produit = produit;
		this.type = type;
		this.quantite = quantite;
		this.document = document;
	}
}