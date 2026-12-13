package fr.ediapo.backend.service;

import fr.ediapo.backend.model.dto.DiapoDTO;
import fr.ediapo.backend.model.dto.EtapeContentRequest;
import fr.ediapo.backend.model.dto.EtapeDTO;
import fr.ediapo.backend.model.dto.EtapeOrderRequest;
import fr.ediapo.backend.model.dto.EtapeRequest;

public interface EtapeService {

	EtapeDTO add(String lien, EtapeRequest request);

	EtapeDTO updateContent(String lien, String etapeId, EtapeContentRequest request);

	void delete(String lien, String etapeId);

	DiapoDTO reorder(String lien, EtapeOrderRequest request);
}
