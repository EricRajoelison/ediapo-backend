package fr.ediapo.backend.service;

import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.DiapoRequest;

public interface DiapoService {

	DiapoDTO create(DiapoRequest request);

	DiapoDTO get(String lien);

	DiapoDTO update(String lien, DiapoRequest request);
}
