package fr.ediapo.backend.client.youversion;

import fr.ediapo.backend.client.BibleSource;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.exception.BibleVersionNotAllowedException;
import fr.ediapo.backend.exception.PassageNotFoundException;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
import fr.ediapo.backend.model.dto.PassageDTO;
import fr.ediapo.backend.model.dto.PassageVerseDTO;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads the YouVersion Bible list and keeps only the versions whose licence was accepted. */
@Component
public class YouVersionBibleSource implements BibleSource {

	// Safety net against a token that never ends.
	private static final int MAX_PAGES = 20;
	// One entry per language: far below this.
	private static final int CACHE_MAX_SIZE = 10;
	private static final int PASSAGE_CACHE_MAX_SIZE = 500;
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final YouVersionApiClient apiClient;
	private final Set<Integer> allowedBibleIds;
	// Successful answers only, by language: a failure is never kept, so the next request tries again.
	private final Cache<String, List<BibleVersionDTO>> cache;
	// Passages by full reference, in memory only: the text is never stored in the database.
	private final Cache<String, PassageDTO> passageCache;

	YouVersionBibleSource(YouVersionApiClient apiClient,
			@Value("${ediapo.youversion.allowed-bible-ids:93,96}") Set<Integer> allowedBibleIds,
			@Value("${ediapo.youversion.versions-cache-ttl:1h}") Duration cacheTtl,
			@Value("${ediapo.youversion.passages-cache-ttl:10m}") Duration passagesCacheTtl) {
		this.apiClient = apiClient;
		this.allowedBibleIds = allowedBibleIds;
		this.cache = Caffeine.newBuilder().expireAfterWrite(cacheTtl).maximumSize(CACHE_MAX_SIZE).build();
		this.passageCache = Caffeine.newBuilder().expireAfterWrite(passagesCacheTtl)
				.maximumSize(PASSAGE_CACHE_MAX_SIZE).build();
	}

	@Override
	public List<BibleVersionDTO> findVersions(String language) {
		// One computation per key even under concurrent requests; an exception leaves nothing cached.
		return cache.get(language, this::readVersions);
	}

	private List<BibleVersionDTO> readVersions(String language) {
		List<BibleVersionDTO> versions = new ArrayList<>();
		String pageToken = null;
		for (int page = 0; page < MAX_PAGES; page++) {
			JsonNode answer = parse(apiClient.fetchBibles(language, pageToken));
			JsonNode data = answer.path("data");
			if (!data.isArray()) {
				throw new BibleSourceUnavailableException("YouVersion answer has no \"data\" list");
			}
			for (JsonNode bible : data) {
				int id = bible.path("id").asInt();
				if (!bible.path("id").isInt()) {
					throw new BibleSourceUnavailableException("YouVersion Bible entry has no numeric id");
				}
				if (allowedBibleIds.contains(id)) {
					versions.add(new BibleVersionDTO(id, bible.path("title").asString(),
							bible.path("abbreviation").asString(), bible.path("language_tag").asString()));
				}
			}
			pageToken = answer.path("next_page_token").asString(null);
			if (pageToken == null || pageToken.isEmpty()) {
				return List.copyOf(versions);
			}
		}
		throw new BibleSourceUnavailableException("YouVersion Bible list has more than " + MAX_PAGES + " pages");
	}

	@Override
	public PassageDTO findPassage(int versionId, String book, int chapter, String verses) {
		String key = versionId + "|" + book + "|" + chapter + "|" + verses;
		return passageCache.get(key, k -> readPassage(versionId, book, chapter, verses));
	}

	@Override
	public PassageDTO findPassage(int versionId, String book, int chapter, Integer startVerse, int endChapter,
			Integer endVerse) {
		String key = versionId + "|" + book + "|" + chapter + "|" + startVerse + "|" + endChapter + "|" + endVerse;
		return passageCache.get(key, k -> readChapters(versionId, book, chapter, startVerse, endChapter, endVerse));
	}

	private JsonNode readBible(int versionId) {
		// Licence check first: a version that is not allowed never reaches YouVersion.
		if (!allowedBibleIds.contains(versionId)) {
			throw new BibleVersionNotAllowedException(versionId);
		}
		JsonNode bible = parse(apiClient.fetchBible(versionId));
		if (bible.path("title").asString("").isBlank()) {
			throw new BibleSourceUnavailableException("YouVersion Bible " + versionId + " has no title");
		}
		return bible;
	}

	private PassageDTO readPassage(int versionId, String book, int chapter, String verses) {
		JsonNode bible = readBible(versionId);
		JsonNode answer = fetchPassage(versionId, book + "." + chapter + (verses == null ? "" : "." + verses));
		return new PassageDTO(answer.path("reference").asString(), versionId, bible.path("title").asString(),
				copyrightOf(bible), PassageHtmlParser.parse(answer.path("content").asString(), chapter));
	}

	/** One call per chapter, each whole: YouVersion refuses a range across chapters. The bounds are cut here. */
	private PassageDTO readChapters(int versionId, String book, int chapter, Integer startVerse, int endChapter,
			Integer endVerse) {
		JsonNode bible = readBible(versionId);
		List<PassageVerseDTO> verses = new ArrayList<>();
		String bookName = null;
		for (int current = chapter; current <= endChapter; current++) {
			JsonNode answer = fetchPassage(versionId, book + "." + current);
			if (bookName == null) {
				String reference = answer.path("reference").asString();
				int space = reference.lastIndexOf(' ');
				bookName = space > 0 ? reference.substring(0, space) : reference;
			}
			List<PassageVerseDTO> chapterVerses = PassageHtmlParser.parse(answer.path("content").asString(),
					current);
			if (current == chapter && startVerse != null) {
				chapterVerses = chapterVerses.stream().filter(v -> v.number() >= startVerse).toList();
				if (chapterVerses.isEmpty() || chapterVerses.get(0).number() != startVerse) {
					throw new PassageNotFoundException(book + "." + current + "." + startVerse);
				}
			}
			if (current == endChapter && endVerse != null) {
				chapterVerses = chapterVerses.stream().filter(v -> v.number() <= endVerse).toList();
				if (chapterVerses.isEmpty() || chapterVerses.get(chapterVerses.size() - 1).number() != endVerse) {
					throw new PassageNotFoundException(book + "." + current + "." + endVerse);
				}
			}
			verses.addAll(chapterVerses);
		}
		String reference = bookName + " " + chapter + (startVerse == null ? "" : ":" + startVerse) + "-"
				+ endChapter + (endVerse == null ? "" : ":" + endVerse);
		return new PassageDTO(reference, versionId, bible.path("title").asString(), copyrightOf(bible),
				List.copyOf(verses));
	}

	private JsonNode fetchPassage(int versionId, String passage) {
		JsonNode answer = parse(apiClient.fetchPassage(versionId, passage));
		if (!answer.path("content").isString() || !answer.path("reference").isString()) {
			throw new BibleSourceUnavailableException("YouVersion passage answer has no content or reference");
		}
		return answer;
	}

	private static String copyrightOf(JsonNode bible) {
		for (String field : List.of("copyright", "promotional_content")) {
			String value = bible.path(field).asString(null);
			if (value != null && !value.isBlank()) {
				return value.strip();
			}
		}
		return null;
	}

	private static JsonNode parse(String json) {
		try {
			return JSON.readTree(json);
		}
		catch (JacksonException e) {
			throw new BibleSourceUnavailableException("YouVersion answered with unreadable JSON", e);
		}
	}
}
