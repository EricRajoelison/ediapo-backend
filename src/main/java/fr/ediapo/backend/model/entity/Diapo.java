package fr.ediapo.backend.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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

	@OneToMany(mappedBy = "diapo", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("position ASC")
	private List<Etape> etapes = new ArrayList<>();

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

	public List<Etape> getEtapes() {
		return List.copyOf(etapes);
	}

	/**
	 * Inserts a new étape at the 1-based {@code position} (end when null), shifting the following ones.
	 *
	 * @throws IllegalArgumentException when the position is outside 1..size+1
	 */
	public Etape addEtape(String type, String contenu, Integer position) {
		int target = position == null ? etapes.size() + 1 : position;
		if (target < 1 || target > etapes.size() + 1) {
			throw new IllegalArgumentException("position " + target + " outside 1.." + (etapes.size() + 1));
		}
		Etape etape = new Etape(this, type, contenu);
		etapes.add(target - 1, etape);
		renumber();
		return etape;
	}

	public Optional<Etape> findEtape(UUID reference) {
		return etapes.stream().filter(etape -> etape.getReference().equals(reference)).findFirst();
	}

	public void removeEtape(Etape etape) {
		etapes.remove(etape);
		renumber();
	}

	/** Reorders to match {@code ordered}, which must list every étape of this diapo exactly once. */
	public void reorderEtapes(List<UUID> ordered) {
		if (ordered.size() != etapes.size() || new HashSet<>(ordered).size() != ordered.size()) {
			throw new IllegalArgumentException("order list does not match the étapes");
		}
		List<Etape> reordered = new ArrayList<>();
		for (UUID reference : ordered) {
			reordered.add(findEtape(reference)
					.orElseThrow(() -> new IllegalArgumentException("unknown étape " + reference)));
		}
		etapes.clear();
		etapes.addAll(reordered);
		renumber();
	}

	private void renumber() {
		for (int i = 0; i < etapes.size(); i++) {
			etapes.get(i).setPosition(i + 1);
		}
	}
}
