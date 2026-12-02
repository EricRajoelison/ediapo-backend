package fr.ediapo.backend.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ediapo.backend.client.youversion.YouVersionApiClient;
import fr.ediapo.backend.client.youversion.YouVersionBibleSource;
import fr.ediapo.backend.service.BibleServiceImpl;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BibleController.class)
@Import({ BibleServiceImpl.class, YouVersionBibleSource.class })
// Cache off: these tests reuse a language with different answers. The cache has its own test class.
@TestPropertySource(properties = { "ediapo.youversion.allowed-bible-ids=93,96",
		"ediapo.youversion.versions-cache-ttl=0s" })
class BibleEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	// The only thing replaced: the HTTP call to the YouVersion API.
	@MockitoBean
	private YouVersionApiClient apiClient;

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("youversion/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	@Test
	void listsTheFrenchVersionsAndKeepsOnlyTheAllowedOnes() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenReturn(fixture("bibles-fr.json"));

		mockMvc.perform(get("/api/bibles").param("language", "fr"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(93))
				.andExpect(jsonPath("$[0].title").value("Louis Segond 1910"))
				.andExpect(jsonPath("$[0].abbreviation").value("LSG"))
				.andExpect(jsonPath("$[0].language").value("fr"));
	}

	@Test
	void followsThePagesOfTheListUntilTheAllowedVersionIsFound() throws Exception {
		when(apiClient.fetchBibles("mg", null)).thenReturn(fixture("bibles-mg-page1.json"));
		when(apiClient.fetchBibles("mg", "page-2")).thenReturn(fixture("bibles-mg-page2.json"));

		mockMvc.perform(get("/api/bibles").param("language", "mg"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(96))
				.andExpect(jsonPath("$[0].title").value("Baiboly Malagasy"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "en", "FR", "", "fr&x=1", "xx" })
	void refusesAnInvalidLanguageBeforeAnyExternalCall(String language) throws Exception {
		mockMvc.perform(get("/api/bibles").param("language", language))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Langue de Bible invalide : choisissez fr ou mg."));

		verifyNoInteractions(apiClient);
	}

	@Test
	void refusesARequestWithoutLanguage() throws Exception {
		mockMvc.perform(get("/api/bibles"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Langue de Bible invalide : choisissez fr ou mg."));

		verifyNoInteractions(apiClient);
	}

	@Test
	void answers502WhenTheSourceIsUnavailable() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenThrow(new BibleSourceUnavailableException("timeout"));

		mockMvc.perform(get("/api/bibles").param("language", "fr"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.message").value(
						"La source des versions de la Bible est indisponible. Réessayez plus tard."));
	}

	@Test
	void answers502WhenTheSourceAnswersWithUnreadableJson() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenReturn("<html>oops</html>");

		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isBadGateway());
	}

	@Test
	void answers502WhenTheAnswerHasNoDataList() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenReturn("{\"error\":\"quota\"}");

		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isBadGateway());
	}

	@Test
	void answers502WhenABibleEntryHasNoNumericId() throws Exception {
		when(apiClient.fetchBibles("fr", null)).thenReturn("{\"data\":[{\"bible_id\":93,\"title\":\"x\"}]}");

		mockMvc.perform(get("/api/bibles").param("language", "fr")).andExpect(status().isBadGateway());
	}
}
