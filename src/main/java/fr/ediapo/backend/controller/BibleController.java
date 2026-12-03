package fr.ediapo.backend.controller;

import fr.ediapo.backend.exception.InvalidBibleLanguageException;
import fr.ediapo.backend.exception.InvalidBibleReferenceException;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
import fr.ediapo.backend.model.dto.PassageDTO;
import fr.ediapo.backend.service.BibleService;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bibles")
public class BibleController {

	// Only the languages of the readings: French and Malagasy.
	private static final Set<String> SUPPORTED_LANGUAGES = Set.of("fr", "mg");

	// The 66 books, as USFM codes.
	private static final Set<String> USFM_BOOKS = Set.of("GEN", "EXO", "LEV", "NUM", "DEU", "JOS", "JDG", "RUT",
			"1SA", "2SA", "1KI", "2KI", "1CH", "2CH", "EZR", "NEH", "EST", "JOB", "PSA", "PRO", "ECC", "SNG", "ISA",
			"JER", "LAM", "EZK", "DAN", "HOS", "JOL", "AMO", "OBA", "JON", "MIC", "NAM", "HAB", "ZEP", "HAG", "ZEC",
			"MAL", "MAT", "MRK", "LUK", "JHN", "ACT", "ROM", "1CO", "2CO", "GAL", "EPH", "PHP", "COL", "1TH", "2TH",
			"1TI", "2TI", "TIT", "PHM", "HEB", "JAS", "1PE", "2PE", "1JN", "2JN", "3JN", "JUD", "REV");
	// Psalms has the most chapters: 150.
	private static final int MAX_CHAPTER = 150;
	private static final Pattern CHAPTER = Pattern.compile("\\d{1,3}");
	private static final Pattern VERSES = Pattern.compile("(\\d{1,3})(?:-(\\d{1,3}))?");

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

	@GetMapping("/{versionId}/passages")
	ResponseEntity<PassageDTO> getPassage(@PathVariable int versionId,
			@RequestParam(required = false) String book, @RequestParam(required = false) String chapter,
			@RequestParam(required = false) String verses) {
		if (book == null || !USFM_BOOKS.contains(book)) {
			throw new InvalidBibleReferenceException("book " + book);
		}
		if (chapter == null || !CHAPTER.matcher(chapter).matches() || Integer.parseInt(chapter) < 1
				|| Integer.parseInt(chapter) > MAX_CHAPTER) {
			throw new InvalidBibleReferenceException("chapter " + chapter);
		}
		if (verses != null) {
			Matcher range = VERSES.matcher(verses);
			if (!range.matches() || Integer.parseInt(range.group(1)) < 1 || (range.group(2) != null
					&& Integer.parseInt(range.group(2)) < Integer.parseInt(range.group(1)))) {
				throw new InvalidBibleReferenceException("verses " + verses);
			}
		}
		return ResponseEntity.ok(bibleService.getPassage(versionId, book, Integer.parseInt(chapter), verses));
	}
}
