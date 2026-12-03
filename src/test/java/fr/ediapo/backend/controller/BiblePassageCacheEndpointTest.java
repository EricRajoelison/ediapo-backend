package fr.ediapo.backend.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ediapo.backend.client.youversion.YouVersionApiClient;
import fr.ediapo.backend.client.youversion.YouVersionBibleSource;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.service.BibleServiceImpl;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

class BiblePassageCacheEndpointTest {

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("youversion/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	@Nested
	@WebMvcTest(BibleController.class)
	@Import({ BibleServiceImpl.class, YouVersionBibleSource.class })
	// The cache lives in a singleton bean: a fresh context per test keeps each test's cache empty.
	@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
	@TestPropertySource(properties = { "ediapo.youversion.allowed-bible-ids=93,96",
			"ediapo.youversion.passages-cache-ttl=10m" })
	class Enabled {

		@Autowired
		private MockMvc mockMvc;

		@MockitoBean
		private YouVersionApiClient apiClient;

		@Test
		void callsYouVersionOnceForTheSameReference() throws Exception {
			when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
			when(apiClient.fetchPassage(93, "JHN.3.16-18")).thenReturn(fixture("passage-93-jhn-3-16-18.json"));

			for (int i = 0; i < 2; i++) {
				mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
						.param("verses", "16-18"))
						.andExpect(status().isOk())
						.andExpect(jsonPath("$.verses.length()").value(3));
			}

			verify(apiClient, times(1)).fetchPassage(93, "JHN.3.16-18");
			verify(apiClient, times(1)).fetchBible(93);
		}

		@Test
		void cachesAMultiChapterPassageAsAWhole() throws Exception {
			when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
			when(apiClient.fetchPassage(93, "JHN.14")).thenReturn(fixture("passage-93-jhn-14.json"));
			when(apiClient.fetchPassage(93, "JHN.15")).thenReturn(fixture("passage-93-jhn-15.json"));

			for (int i = 0; i < 2; i++) {
				mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
						.param("verses", "31").param("endChapter", "15").param("endVerse", "2"))
						.andExpect(status().isOk());
			}

			verify(apiClient, times(1)).fetchPassage(93, "JHN.14");
			verify(apiClient, times(1)).fetchPassage(93, "JHN.15");
		}

		@Test
		void keepsTwoDifferentReferencesApart() throws Exception {
			when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
			when(apiClient.fetchPassage(93, "JHN.3.16-18")).thenReturn(fixture("passage-93-jhn-3-16-18.json"));
			when(apiClient.fetchPassage(93, "JHN.3.16")).thenReturn(fixture("passage-93-jhn-3-16.json"));

			mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
					.param("verses", "16-18")).andExpect(jsonPath("$.verses.length()").value(3));
			mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
					.param("verses", "16")).andExpect(jsonPath("$.verses.length()").value(1));
		}

		@Test
		void doesNotKeepAFailureSoTheNextRequestTriesAgain() throws Exception {
			when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
			when(apiClient.fetchPassage(93, "JHN.3.16"))
					.thenThrow(new BibleSourceUnavailableException("timeout"))
					.thenReturn(fixture("passage-93-jhn-3-16.json"));

			mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
					.param("verses", "16")).andExpect(status().isBadGateway());
			mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
					.param("verses", "16")).andExpect(status().isOk());
		}
	}

	@Nested
	@WebMvcTest(BibleController.class)
	@Import({ BibleServiceImpl.class, YouVersionBibleSource.class })
	@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
	@TestPropertySource(properties = { "ediapo.youversion.allowed-bible-ids=93,96",
			"ediapo.youversion.passages-cache-ttl=0s" })
	class Disabled {

		@Autowired
		private MockMvc mockMvc;

		@MockitoBean
		private YouVersionApiClient apiClient;

		@Test
		void callsYouVersionEachTimeWhenTheTtlIsZero() throws Exception {
			when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
			when(apiClient.fetchPassage(93, "JHN.3.16")).thenReturn(fixture("passage-93-jhn-3-16.json"));

			for (int i = 0; i < 2; i++) {
				mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
						.param("verses", "16")).andExpect(status().isOk());
			}

			verify(apiClient, times(2)).fetchPassage(93, "JHN.3.16");
		}
	}
}
