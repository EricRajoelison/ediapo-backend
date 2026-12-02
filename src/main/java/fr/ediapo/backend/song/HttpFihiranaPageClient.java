package fr.ediapo.backend.song;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
class HttpFihiranaPageClient implements FihiranaPageClient {

	private static final Duration TIMEOUT = Duration.ofSeconds(5);

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
	private final String baseUrl;

	HttpFihiranaPageClient(
			@Value("${ediapo.fihirana.base-url:https://fihirana.org/par-numero/recherche-multiple/}") String baseUrl) {
		this.baseUrl = baseUrl;
	}

	@Override
	public String fetchResultPage(String number) {
		URI uri = UriComponentsBuilder.fromUriString(baseUrl)
				.queryParam("fihirana_numbers", number)
				.encode()
				.build()
				.toUri();
		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(TIMEOUT)
				.header("User-Agent", "ediapo-backend")
				.GET()
				.build();
		try {
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200) {
				throw new SongSourceUnavailableException("fihirana.org answered HTTP " + response.statusCode());
			}
			return response.body();
		}
		catch (IOException e) {
			throw new SongSourceUnavailableException("fihirana.org unreachable", e);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new SongSourceUnavailableException("Interrupted while calling fihirana.org", e);
		}
	}
}
