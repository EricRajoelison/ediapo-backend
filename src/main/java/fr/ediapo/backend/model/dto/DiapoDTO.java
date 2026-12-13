package fr.ediapo.backend.model.dto;

import java.time.LocalDate;
import java.util.List;

/** A diapo as exposed by the API. The internal id never appears; {@code lien} is the private link. */
public record DiapoDTO(
		String lien,
		String titre,
		int liturgie,
		LocalDate dateCulte,
		String couleurTheme,
		String couleurTexte,
		List<EtapeDTO> etapes) {
}
