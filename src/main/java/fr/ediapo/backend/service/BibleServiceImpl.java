package fr.ediapo.backend.service;

import fr.ediapo.backend.client.BibleSource;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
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
}
