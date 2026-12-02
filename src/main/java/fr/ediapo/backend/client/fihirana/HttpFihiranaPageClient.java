package fr.ediapo.backend.client.fihirana;

import fr.ediapo.backend.exception.SongSourceUnavailableException;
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

	private final HttpClient httpClient;
	private final String baseUrl;
	private final Duration timeout;

	HttpFihiranaPageClient(
			@Value("${ediapo.fihirana.base-url:https://fihirana.org/par-numero/recherche-multiple/}") String baseUrl,
			@Value("${ediapo.fihirana.timeout:5s}") Duration timeout) {
		this.baseUrl = baseUrl;
		this.timeout = timeout;
		this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
	}

	@Override
	public String fetchResultPage(String number) {
		URI uri = UriComponentsBuilder.fromUriString(baseUrl)
				.queryParam("fihirana_numbers", number)
				.encode()
				.build()
				.toUri();
		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(timeout)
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
