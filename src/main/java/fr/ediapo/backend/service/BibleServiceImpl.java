package fr.ediapo.backend.service;

import fr.ediapo.backend.client.BibleSource;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
import fr.ediapo.backend.model.dto.PassageDTO;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BibleServiceImpl implements BibleService {

	private final BibleSource bibleSource;

	BibleServiceImpl(BibleSource bibleSource) {
		this.bibleSource = bibleSource;
	}

	@Override
	public List<BibleVersionDTO> getVersions(String language) {
		return bibleSource.findVersions(language);
	}

	@Override
	public PassageDTO getPassage(int versionId, String book, int chapter, String verses) {
		return bibleSource.findPassage(versionId, book, chapter, verses);
	}

	@Override
	public PassageDTO getPassage(int versionId, String book, int chapter, Integer startVerse, int endChapter,
			Integer endVerse) {
		return bibleSource.findPassage(versionId, book, chapter, startVerse, endChapter, endVerse);
	}
}
