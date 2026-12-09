package fr.ediapo.backend.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Body to create or fully replace the fields of a diapo. Messages are user-facing French. */
public record DiapoRequest(
		@NotBlank(message = "Le titre est obligatoire.")
		@Size(max = 200, message = "Le titre ne peut pas dépasser 200 caractères.")
		String titre,
		@NotNull(message = "La liturgie est obligatoire.")
		@Min(value = 1, message = "La liturgie doit être comprise entre 1 et 4.")
		@Max(value = 4, message = "La liturgie doit être comprise entre 1 et 4.")
		Integer liturgie,
		@NotNull(message = "La date du culte est obligatoire.")
		LocalDate dateCulte,
		@NotNull(message = "La couleur du thème est obligatoire.")
		@Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "La couleur du thème doit être au format #RRGGBB.")
		String couleurTheme) {

	// String.strip() keeps non-breaking spaces (U+00A0), so strip every Unicode space/control character ourselves.
	private static final java.util.regex.Pattern EDGE_SPACES = java.util.regex.Pattern.compile("^[\\p{Z}\\s\\p{Cc}]+|[\\p{Z}\\s\\p{Cc}]+$");

	/** Strips the title before validation, so a title made only of (Unicode) spaces is refused. */
	public DiapoRequest {
		titre = titre == null ? null : EDGE_SPACES.matcher(titre).replaceAll("");
	}
}
