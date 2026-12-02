package fr.ediapo.backend.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ediapo.backend.client.youversion.YouVersionApiClient;
import fr.ediapo.backend.client.youversion.YouVersionBibleSource;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.service.BibleServiceImpl;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BibleController.class)
@Import({ BibleServiceImpl.class, YouVersionBibleSource.class })
// The cache lives in a singleton bean: a fresh context per test keeps each test's cache empty.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@TestPropertySource(properties = { "ediapo.youversion.allowed-bible-ids=93,96",
		"ediapo.youversion.versions-cache-ttl=10m" })
class BibleCacheEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private YouVersionApiClient apiClient;

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("youversion/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	@Test
	void callsYouVersionOnceForTheSameLanguage() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenReturn(fixture("bibles-fr.json"));

		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isOk());
		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isOk());

		verify(apiClient, times(1)).fetchBibles("fr", null);
	}

	@Test
	void keepsALanguageApartFromTheOther() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenReturn(fixture("bibles-fr.json"));
		when(apiClient.fetchBibles("mg", null)).thenReturn(fixture("bibles-mg-page2.json"));

		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isOk());
		mockMvc.perform(get("/api/bibles").param("language", "mg")).andExpect(status().isOk());

		verify(apiClient, times(1)).fetchBibles("fr", null);
		verify(apiClient, times(1)).fetchBibles("mg", null);
	}

	@Test
	void doesNotKeepAFailureSoTheNextRequestTriesAgain() throws Exception {
		when(apiClient.fetchBibles("fr", null))
				.thenThrow(new BibleSourceUnavailableException("timeout"))
				.thenReturn(fixture("bibles-fr.json"));

		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isBadGateway());
		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isOk());

		verify(apiClient, times(2)).fetchBibles("fr", null);
	}
}
