package fr.ediapo.backend.service;

import fr.ediapo.backend.model.dto.BibleVersionDTO;
import fr.ediapo.backend.model.dto.PassageDTO;
import java.util.List;

public interface BibleService {

	List<BibleVersionDTO> getVersions(String language);

	PassageDTO getPassage(int versionId, String book, int chapter, String verses);

	PassageDTO getPassage(int versionId, String book, int chapter, Integer startVerse, int endChapter,
			Integer endVerse);
}
