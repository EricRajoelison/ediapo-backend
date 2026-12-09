package fr.ediapo.backend.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One étape of a diapo. Created and ordered only through {@link Diapo}. */
@Entity
@Table(name = "etape")
public class Etape {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, updatable = false)
	private UUID reference;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "diapo_id", nullable = false, updatable = false)
	private Diapo diapo;

	@Column(nullable = false, updatable = false)
	private String type;

	@Column(nullable = false)
	private int position;

	/** JSON text of the structured content. */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private String contenu;

	protected Etape() {
	}

	Etape(Diapo diapo, String type, String contenu) {
		this.reference = UUID.randomUUID();
		this.diapo = diapo;
		this.type = type;
		this.contenu = contenu;
	}

	void setPosition(int position) {
		this.position = position;
	}

	public void setContenu(String contenu) {
		this.contenu = contenu;
	}

	public UUID getReference() {
		return reference;
	}

	public String getType() {
		return type;
	}

	public int getPosition() {
		return position;
	}

	public String getContenu() {
		return contenu;
	}
}
