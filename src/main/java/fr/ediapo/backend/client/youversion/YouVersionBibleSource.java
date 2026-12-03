package fr.ediapo.backend.client.youversion;

import fr.ediapo.backend.client.BibleSource;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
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
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final YouVersionApiClient apiClient;
	private final Set<Integer> allowedBibleIds;
	// Successful answers only, by language: a failure is never kept, so the next request tries again.
	private final Cache<String, List<BibleVersionDTO>> cache;

	YouVersionBibleSource(YouVersionApiClient apiClient,
			@Value("${ediapo.youversion.allowed-bible-ids:93,96}") Set<Integer> allowedBibleIds,
			@Value("${ediapo.youversion.versions-cache-ttl:1h}") Duration cacheTtl) {
		this.apiClient = apiClient;
		this.allowedBibleIds = allowedBibleIds;
		this.cache = Caffeine.newBuilder().expireAfterWrite(cacheTtl).maximumSize(CACHE_MAX_SIZE).build();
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

	private static JsonNode parse(String json) {
		try {
			return JSON.readTree(json);
		}
		catch (JacksonException e) {
			throw new BibleSourceUnavailableException("YouVersion answered with unreadable JSON", e);
		}
	}
}
