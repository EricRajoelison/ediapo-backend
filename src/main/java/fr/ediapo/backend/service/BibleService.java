package fr.ediapo.backend.service;

import fr.ediapo.backend.model.dto.BibleVersionDTO;
import java.util.List;

public interface BibleService {

	List<BibleVersionDTO> getVersions(String language);
}
