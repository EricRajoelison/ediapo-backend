package fr.ediapo.backend.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** A diapo: the whole deck of a Sunday service. Identified outside by its private {@code lien}. */
@Entity
@Table(name = "diapo")
public class Diapo {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, updatable = false)
	private String lien;

	@Column(nullable = false)
	private String titre;

	@Column(nullable = false)
	private int liturgie;

	@Column(name = "date_culte", nullable = false)
	private LocalDate dateCulte;

	@Column(name = "couleur_theme", nullable = false)
	private String couleurTheme;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Diapo() {
	}

	public Diapo(String lien, String titre, int liturgie, LocalDate dateCulte, String couleurTheme) {
		this.lien = lien;
		this.titre = titre;
		this.liturgie = liturgie;
		this.dateCulte = dateCulte;
		this.couleurTheme = couleurTheme;
	}

	public void update(String titre, int liturgie, LocalDate dateCulte, String couleurTheme) {
		this.titre = titre;
		this.liturgie = liturgie;
		this.dateCulte = dateCulte;
		this.couleurTheme = couleurTheme;
	}

	public String getLien() {
		return lien;
	}

	public String getTitre() {
		return titre;
	}

	public int getLiturgie() {
		return liturgie;
	}

	public LocalDate getDateCulte() {
		return dateCulte;
	}

	public String getCouleurTheme() {
		return couleurTheme;
	}
}
