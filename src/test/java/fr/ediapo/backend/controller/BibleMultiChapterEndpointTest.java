package fr.ediapo.backend.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ediapo.backend.client.youversion.YouVersionApiClient;
import fr.ediapo.backend.client.youversion.YouVersionBibleSource;
import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.exception.PassageNotFoundException;
import fr.ediapo.backend.service.BibleServiceImpl;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Passages over several chapters: one YouVersion call per chapter. The chapter fixtures
 * ({@code passage-93-jhn-14/15/16.json}) keep the real answer format but are trimmed by hand to a few verses.
 */
@WebMvcTest(BibleController.class)
@Import({ BibleServiceImpl.class, YouVersionBibleSource.class })
@TestPropertySource(properties = { "ediapo.youversion.allowed-bible-ids=93,96",
		"ediapo.youversion.versions-cache-ttl=0s", "ediapo.youversion.passages-cache-ttl=0s",
		"ediapo.youversion.max-passage-chapters=3" })
class BibleMultiChapterEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private YouVersionApiClient apiClient;

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("youversion/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	private void givenChapters() throws IOException {
		when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
		when(apiClient.fetchPassage(93, "JHN.14")).thenReturn(fixture("passage-93-jhn-14.json"));
		when(apiClient.fetchPassage(93, "JHN.15")).thenReturn(fixture("passage-93-jhn-15.json"));
		when(apiClient.fetchPassage(93, "JHN.16")).thenReturn(fixture("passage-93-jhn-16.json"));
	}

	@Test
	void joinsTwoChaptersInOrderWithTheChapterOfEachVerse() throws Exception {
		givenChapters();

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "31").param("endChapter", "15").param("endVerse", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reference").value("Jean 14:31-15:2"))
				.andExpect(jsonPath("$.versionName").value("Bible Segond 1910"))
				.andExpect(jsonPath("$.verses.length()").value(3))
				.andExpect(jsonPath("$.verses[0].chapter").value(14))
				.andExpect(jsonPath("$.verses[0].number").value(31))
				.andExpect(jsonPath("$.verses[1].chapter").value(15))
				.andExpect(jsonPath("$.verses[1].number").value(1))
				.andExpect(jsonPath("$.verses[2].chapter").value(15))
				.andExpect(jsonPath("$.verses[2].number").value(2))
				.andExpect(jsonPath("$.verses[2].text").value("Texte Jean 15 verset 2."));
	}

	@Test
	void joinsThreeChapters() throws Exception {
		givenChapters();

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "30").param("endChapter", "16").param("endVerse", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(2 + 3 + 1))
				.andExpect(jsonPath("$.verses[0].number").value(30))
				.andExpect(jsonPath("$.verses[2].chapter").value(15))
				.andExpect(jsonPath("$.verses[5].chapter").value(16))
				.andExpect(jsonPath("$.verses[5].number").value(1));
	}

	@Test
	void givesWholeChaptersWhenNoVerseIsGiven() throws Exception {
		givenChapters();

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("endChapter", "15"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reference").value("Jean 14-15"))
				.andExpect(jsonPath("$.verses.length()").value(5));
	}

	@Test
	void everyVerseOfASingleChapterPassageAlsoCarriesItsChapter() throws Exception {
		when(apiClient.fetchBible(93)).thenReturn(fixture("bible-93.json"));
		when(apiClient.fetchPassage(93, "JHN.3.16")).thenReturn(fixture("passage-93-jhn-3-16.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "16"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses[0].chapter").value(3));
	}

	@ParameterizedTest
	@CsvSource({
			// end before start
			"15, 1, 14, 2", "14, 5, 14, 2",
			// more chapters than the bound (3)
			"14, 1, 17, 1",
			// malformed or out of range
			"14, 1, abc, 1", "14, 1, 0, 1", "14, 1, 999, 1", "14, 1, 15, abc", "14, 1, 15, 0", "14, 1, 15, 99999",
			// an end verse without end chapter is handled in another test
			"14, 1-3, 15, 2" })
	void refusesAnInvalidRangeBeforeAnyExternalCall(String chapter, String verses, String endChapter,
			String endVerse) throws Exception {
		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", chapter)
				.param("verses", verses).param("endChapter", endChapter).param("endVerse", endVerse))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Référence biblique invalide."));

		verifyNoInteractions(apiClient);
	}

	@Test
	void refusesAnEndVerseWithoutEndChapter() throws Exception {
		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "1").param("endVerse", "2"))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(apiClient);
	}

	@Test
	void answers404WhenAChapterInTheMiddleDoesNotExist() throws Exception {
		givenChapters();
		when(apiClient.fetchPassage(93, "JHN.15")).thenThrow(new PassageNotFoundException("JHN.15"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "30").param("endChapter", "16").param("endVerse", "1"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Ce passage est introuvable."));
	}

	@Test
	void answers404WhenTheStartVerseDoesNotExistInTheFirstChapter() throws Exception {
		givenChapters();

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "99").param("endChapter", "15").param("endVerse", "2"))
				.andExpect(status().isNotFound());
	}

	@Test
	void answers404WhenTheEndVerseDoesNotExistInTheLastChapter() throws Exception {
		givenChapters();

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "31").param("endChapter", "15").param("endVerse", "99"))
				.andExpect(status().isNotFound());
	}

	@Test
	void answers502WhenOneOfTheCallsFails() throws Exception {
		givenChapters();
		when(apiClient.fetchPassage(93, "JHN.15")).thenThrow(new BibleSourceUnavailableException("HTTP 500"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "30").param("endChapter", "16").param("endVerse", "1"))
				.andExpect(status().isBadGateway());
	}

	@Test
	void doesNotCallYouVersionAgainstALicenceItDoesNotHave() throws Exception {
		mockMvc.perform(get("/api/bibles/1/passages").param("book", "JHN").param("chapter", "14")
				.param("endChapter", "15"))
				.andExpect(status().isNotFound());

		verify(apiClient, never()).fetchPassage(anyInt(), anyString());
	}

	@Test
	void callsYouVersionOncePerChapter() throws Exception {
		givenChapters();

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "14")
				.param("verses", "31").param("endChapter", "15").param("endVerse", "2"))
				.andExpect(status().isOk());

		verify(apiClient, times(1)).fetchPassage(93, "JHN.14");
		verify(apiClient, times(1)).fetchPassage(93, "JHN.15");
		verify(apiClient, never()).fetchPassage(93, "JHN.16");
	}
}
