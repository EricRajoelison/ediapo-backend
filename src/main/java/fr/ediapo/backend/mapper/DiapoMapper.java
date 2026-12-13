package fr.ediapo.backend.mapper;

import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.EtapeDTO;
import fr.ediapo.backend.model.entity.Diapo;
import fr.ediapo.backend.model.entity.Etape;
import fr.ediapo.backend.util.TextColorUtil;
import tools.jackson.databind.json.JsonMapper;

public final class DiapoMapper {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private DiapoMapper() {
	}

	public static DiapoDTO toDto(Diapo diapo) {
		return new DiapoDTO(diapo.getLien(), diapo.getTitre(), diapo.getLiturgie(), diapo.getDateCulte(),
				diapo.getCouleurTheme(), TextColorUtil.textColorFor(diapo.getCouleurTheme()),
				diapo.getEtapes().stream().map(DiapoMapper::toDto).toList());
	}

	public static EtapeDTO toDto(Etape etape) {
		return new EtapeDTO(etape.getReference().toString(), etape.getType(), etape.getPosition(),
				JSON.readTree(etape.getContenu()));
	}
}
