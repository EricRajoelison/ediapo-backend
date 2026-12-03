package fr.ediapo.backend.client.youversion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Runs against a local loopback server: no access to YouVersion, no real key. */
class HttpYouVersionApiClientTest {

	private static final String KEY = "secret-test-key";

	private HttpServer server;
	private final AtomicReference<String> receivedPath = new AtomicReference<>();
	private final AtomicReference<String> receivedQuery = new AtomicReference<>();
	private final AtomicReference<String> receivedRawQuery = new AtomicReference<>();
	private final AtomicReference<String> receivedKeyHeader = new AtomicReference<>();
	private final AtomicReference<String> receivedUserAgent = new AtomicReference<>();
	private final AtomicInteger calls = new AtomicInteger();
	private volatile int responseStatus = 200;
	private volatile long responseDelayMillis = 0;

	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/", exchange -> {
			calls.incrementAndGet();
			receivedPath.set(exchange.getRequestURI().getPath());
			receivedRawQuery.set(exchange.getRequestURI().getRawQuery());
			String rawQuery = exchange.getRequestURI().getRawQuery();
			receivedQuery.set(rawQuery == null ? "" : URLDecoder.decode(rawQuery, StandardCharsets.UTF_8));
			receivedKeyHeader.set(exchange.getRequestHeaders().getFirst("X-YVP-App-Key"));
			receivedUserAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
			try {
				Thread.sleep(responseDelayMillis);
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			byte[] body = "{\"data\":[]}".getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(responseStatus, body.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(body);
			}
		});
		server.start();
	}

	@AfterEach
	void stopServer() {
		server.stop(0);
	}

	private HttpYouVersionApiClient client(String appKey) {
		String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
		return new HttpYouVersionApiClient(baseUrl, appKey, Duration.ofMillis(500));
	}

	@Test
	void returnsTheBodyAndSendsTheKeyTheLanguageAndAUserAgent() {
		assertThat(client(KEY).fetchBibles("fr", null)).isEqualTo("{\"data\":[]}");

		assertThat(receivedPath.get()).isEqualTo("/v1/bibles");
		assertThat(receivedQuery.get()).contains("language_ranges[]=fr").contains("page_size=99");
		assertThat(receivedQuery.get()).doesNotContain("page_token");
		assertThat(receivedKeyHeader.get()).isEqualTo(KEY);
		assertThat(receivedUserAgent.get()).isEqualTo("ediapo-backend");
	}

	@Test
	void sendsThePageTokenEncoded() {
		client(KEY).fetchBibles("mg", "a b&c=d");

		assertThat(receivedQuery.get()).contains("page_token=a b&c=d");
		assertThat(receivedQuery.get()).contains("language_ranges[]=mg");
	}

	@Test
	void encodesPlusAndBracesOfAPageTokenStrictly() {
		client(KEY).fetchBibles("fr", "a+b/c{d}=");

		assertThat(receivedRawQuery.get()).contains("page_token=a%2Bb%2Fc%7Bd%7D%3D");
	}

	@ParameterizedTest
	@ValueSource(ints = { 401, 403, 404, 429, 500, 503 })
	void reportsTheSourceAsUnavailableOnANon200Answer(int status) {
		responseStatus = status;

		assertThatThrownBy(() -> client(KEY).fetchBibles("fr", null))
				.isInstanceOf(BibleSourceUnavailableException.class)
				.hasMessageContaining(String.valueOf(status))
				.hasMessageNotContaining(KEY);
	}

	@Test
	void reportsTheSourceAsUnavailableWhenItIsTooSlow() {
		responseDelayMillis = 2_000;

		assertThatThrownBy(() -> client(KEY).fetchBibles("fr", null))
				.isInstanceOf(BibleSourceUnavailableException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void reportsTheSourceAsUnavailableWithoutAnyCallWhenTheKeyIsMissing(String blankKey) {
		assertThatThrownBy(() -> client(blankKey).fetchBibles("fr", null))
				.isInstanceOf(BibleSourceUnavailableException.class)
				.hasMessageContaining("YOUVERSION_APP_KEY");

		assertThat(calls.get()).isZero();
	}

	@Test
	void asksForThePassageAsHtmlWithTheKey() {
		assertThat(client(KEY).fetchPassage(93, "JHN.3.16-18")).isEqualTo("{\"data\":[]}");

		assertThat(receivedPath.get()).isEqualTo("/v1/bibles/93/passages/JHN.3.16-18");
		assertThat(receivedQuery.get()).isEqualTo("format=html");
		assertThat(receivedKeyHeader.get()).isEqualTo(KEY);
	}

	@Test
	void asksForTheDescriptionOfABible() {
		client(KEY).fetchBible(96);

		assertThat(receivedPath.get()).isEqualTo("/v1/bibles/96");
		assertThat(receivedKeyHeader.get()).isEqualTo(KEY);
	}

	@Test
	void aMissingPassageIsNotFoundButAMissingBibleIsUnavailable() {
		responseStatus = 404;

		assertThatThrownBy(() -> client(KEY).fetchPassage(93, "JHN.3.99"))
				.isInstanceOf(fr.ediapo.backend.exception.PassageNotFoundException.class);
		assertThatThrownBy(() -> client(KEY).fetchBible(93)).isInstanceOf(BibleSourceUnavailableException.class);
	}

	@Test
	void anyOtherPassageErrorIsUnavailableWithoutLeakingTheKey() {
		responseStatus = 429;

		assertThatThrownBy(() -> client(KEY).fetchPassage(93, "JHN.3"))
				.isInstanceOf(BibleSourceUnavailableException.class)
				.hasMessageNotContaining(KEY);
	}
}
