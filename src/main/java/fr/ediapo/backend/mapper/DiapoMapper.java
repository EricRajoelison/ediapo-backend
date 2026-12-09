package fr.ediapo.backend.mapper;

import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.entity.Diapo;
import fr.ediapo.backend.util.TextColorUtil;
import java.util.List;

public final class DiapoMapper {

	private DiapoMapper() {
	}

	public static DiapoDTO toDto(Diapo diapo) {
		return new DiapoDTO(diapo.getLien(), diapo.getTitre(), diapo.getLiturgie(), diapo.getDateCulte(),
				diapo.getCouleurTheme(), TextColorUtil.textColorFor(diapo.getCouleurTheme()), List.of());
	}
}
