package fr.ediapo.backend.client.fihirana;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.ediapo.backend.exception.SongSourceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs against a local loopback server: no access to fihirana.org. */
class HttpFihiranaPageClientTest {

	private HttpServer server;
	private final AtomicReference<String> receivedQuery = new AtomicReference<>();
	private final AtomicReference<String> receivedUserAgent = new AtomicReference<>();
	private volatile int responseStatus = 200;
	private volatile long responseDelayMillis = 0;

	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/par-numero/recherche-multiple/", exchange -> {
			receivedQuery.set(exchange.getRequestURI().getRawQuery());
			receivedUserAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
			try {
				Thread.sleep(responseDelayMillis);
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			byte[] body = "<html>page</html>".getBytes(StandardCharsets.UTF_8);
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

	private HttpFihiranaPageClient client() {
		String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/par-numero/recherche-multiple/";
		return new HttpFihiranaPageClient(baseUrl, Duration.ofMillis(500));
	}

	@Test
	void returnsThePageBodyAndSendsTheNumberAndAUserAgent() {
		assertThat(client().fetchResultPage("FF2")).isEqualTo("<html>page</html>");
		assertThat(receivedQuery.get()).isEqualTo("fihirana_numbers=FF2");
		assertThat(receivedUserAgent.get()).isEqualTo("ediapo-backend");
	}

	@Test
	void encodesTheNumberInTheQuery() {
		client().fetchResultPage("a b&c=d");
		assertThat(receivedQuery.get()).isEqualTo("fihirana_numbers=a%20b%26c%3Dd");
	}

	@Test
	void reportsTheSourceAsUnavailableOnANon200Answer() {
		responseStatus = 500;
		assertThatThrownBy(() -> client().fetchResultPage("1"))
				.isInstanceOf(SongSourceUnavailableException.class);
	}

	@Test
	void reportsTheSourceAsUnavailableWhenItIsTooSlow() {
		responseDelayMillis = 2_000;
		assertThatThrownBy(() -> client().fetchResultPage("1"))
				.isInstanceOf(SongSourceUnavailableException.class);
	}

	@Test
	void reportsTheSourceAsUnavailableWhenItCannotBeReached() {
		server.stop(0);
		assertThatThrownBy(() -> client().fetchResultPage("1"))
				.isInstanceOf(SongSourceUnavailableException.class);
	}
}
