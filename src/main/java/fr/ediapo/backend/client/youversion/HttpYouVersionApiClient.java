package fr.ediapo.backend.client.youversion;

import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.exception.PassageNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/** Calls the YouVersion API with the application key. The key is never logged nor put in a message. */
@Component
class HttpYouVersionApiClient implements YouVersionApiClient {

	// The largest page YouVersion accepts: fewer round trips.
	private static final int PAGE_SIZE = 99;

	private final HttpClient httpClient;
	private final String baseUrl;
	private final String appKey;
	private final Duration timeout;

	HttpYouVersionApiClient(
			@Value("${ediapo.youversion.base-url:https://api.youversion.com/v1}") String baseUrl,
			@Value("${ediapo.youversion.app-key:}") String appKey,
			@Value("${ediapo.youversion.timeout:5s}") Duration timeout) {
		this.baseUrl = baseUrl;
		this.appKey = appKey;
		this.timeout = timeout;
		this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
	}

	@Override
	public String fetchBibles(String languageRange, String pageToken) {
		if (appKey == null || appKey.isBlank()) {
			throw new BibleSourceUnavailableException("YouVersion app key is missing: set YOUVERSION_APP_KEY");
		}
		// Values go through URI variables so they are encoded strictly (+, /, =, { and & included).
		UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(baseUrl + "/bibles")
				.queryParam("language_ranges[]", "{language}")
				.queryParam("page_size", PAGE_SIZE);
		Map<String, String> variables = new HashMap<>();
		variables.put("language", languageRange);
		if (pageToken != null) {
			uri.queryParam("page_token", "{pageToken}");
			variables.put("pageToken", pageToken);
		}
		return get(uri.encode().buildAndExpand(variables).toUri(), null);
	}

	@Override
	public String fetchBible(int bibleId) {
		return get(URI.create(baseUrl + "/bibles/" + bibleId), null);
	}

	@Override
	public String fetchPassage(int bibleId, String passage) {
		URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/bibles/{bibleId}/passages/{passage}")
				.queryParam("format", "html")
				.encode()
				.buildAndExpand(bibleId, passage)
				.toUri();
		return get(uri, passage);
	}

	/** @param notFoundPassage when not null, a 404 means this passage does not exist instead of "unavailable" */
	private String get(URI uri, String notFoundPassage) {
		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(timeout)
				.header("User-Agent", "ediapo-backend")
				.header("Accept", "application/json")
				.header("X-YVP-App-Key", appKey)
				.GET()
				.build();
		try {
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() == 404 && notFoundPassage != null) {
				throw new PassageNotFoundException(notFoundPassage);
			}
			if (response.statusCode() != 200) {
				throw new BibleSourceUnavailableException("YouVersion answered HTTP " + response.statusCode());
			}
			return response.body();
		}
		catch (IOException e) {
			throw new BibleSourceUnavailableException("YouVersion unreachable", e);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new BibleSourceUnavailableException("Interrupted while calling YouVersion", e);
		}
	}
}
