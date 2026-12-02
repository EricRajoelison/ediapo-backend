package fr.ediapo.backend.controller;

import fr.ediapo.backend.exception.InvalidBibleLanguageException;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
import fr.ediapo.backend.service.BibleService;
import java.util.List;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bibles")
public class BibleController {

	// Only the languages of the readings: French and Malagasy.
	private static final Set<String> SUPPORTED_LANGUAGES = Set.of("fr", "mg");

	private final BibleService bibleService;

	BibleController(BibleService bibleService) {
		this.bibleService = bibleService;
	}

	@GetMapping
	ResponseEntity<List<BibleVersionDTO>> getVersions(@RequestParam(required = false) String language) {
		if (language == null || !SUPPORTED_LANGUAGES.contains(language)) {
			throw new InvalidBibleLanguageException(language);
		}
		return ResponseEntity.ok(bibleService.getVersions(language));
	}
}
