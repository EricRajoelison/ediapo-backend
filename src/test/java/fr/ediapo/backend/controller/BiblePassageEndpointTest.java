package fr.ediapo.backend.controller;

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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Reading a passage through the endpoint. The fixtures in {@code src/test/resources/youversion} are real
 * YouVersion answers (format=html), recorded with a real key on 2026-12-03.
 */
@WebMvcTest(BibleController.class)
@Import({ BibleServiceImpl.class, YouVersionBibleSource.class })
@TestPropertySource(properties = { "ediapo.youversion.allowed-bible-ids=93,96",
		"ediapo.youversion.versions-cache-ttl=0s", "ediapo.youversion.passages-cache-ttl=0s" })
class BiblePassageEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	// The only thing replaced: the HTTP call to the YouVersion API.
	@MockitoBean
	private YouVersionApiClient apiClient;

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("youversion/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	private void givenVersion(int id) throws IOException {
		when(apiClient.fetchBible(id)).thenReturn(fixture("bible-" + id + ".json"));
	}

	@Test
	void returnsTheNumberedVersesOfARange() throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "JHN.3.16-18")).thenReturn(fixture("passage-93-jhn-3-16-18.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "16-18"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reference").value("Jean 3:16-18"))
				.andExpect(jsonPath("$.versionId").value(93))
				.andExpect(jsonPath("$.versionName").value("Bible Segond 1910"))
				.andExpect(jsonPath("$.copyright").doesNotExist())
				.andExpect(jsonPath("$.verses.length()").value(3))
				.andExpect(jsonPath("$.verses[0].number").value(16))
				.andExpect(jsonPath("$.verses[0].text").value(
						"Car Dieu a tant aimé le monde qu’il a donné son Fils unique, afin que quiconque croit en lui ne périsse point, mais qu’il ait la vie éternelle."))
				.andExpect(jsonPath("$.verses[1].number").value(17))
				.andExpect(jsonPath("$.verses[2].number").value(18))
				.andExpect(jsonPath("$.verses[2].text").value(
						"Celui qui croit en lui n’est point jugé; mais celui qui ne croit pas est déjà jugé, parce qu’il n’a pas cru au nom du Fils unique de Dieu."));
	}

	@Test
	void returnsASingleVerse() throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "JHN.3.16")).thenReturn(fixture("passage-93-jhn-3-16.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "16"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(1))
				.andExpect(jsonPath("$.verses[0].number").value(16));
	}

	@Test
	void returnsTheWholeChapterWhenNoVersesAreGiven() throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "JHN.3")).thenReturn(fixture("passage-93-jhn-3.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(36))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[35].number").value(36));
	}

	@Test
	void keepsTheMalagasyCharactersAndDecodesHtmlEntities() throws Exception {
		givenVersion(96);
		when(apiClient.fetchPassage(96, "JHN.3.16-18")).thenReturn(fixture("passage-96-jhn-3-16-18.json"));

		mockMvc.perform(get("/api/bibles/96/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "16-18"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reference").value("Jaona 3:16-18"))
				.andExpect(jsonPath("$.verses[0].text").value(
						"Fa toy izao no nitiavan’Andriamanitra izao tontolo izao: nomeny ny Zanani-lahy Tokana, mba tsy ho very izay rehetra mino Azy, fa hanana fiainana mandrakizay."))
				.andExpect(jsonPath("$.verses[1].text").value(
						"Fa Andriamanitra tsy naniraka ny Zanaka ho amin'izao tontolo izao hanameloka izao tontolo izao, fa mba hamonjeny izao tontolo izao."));
	}

	@Test
	void keepsTheLinesOfAPoemInTheirVerseSeparatedByNewlines() throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "PSA.23")).thenReturn(fixture("passage-93-psa-23.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "PSA").param("chapter", "23"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(6))
				.andExpect(jsonPath("$.verses[0].text").value(
						"Cantique de David.\nL’Éternel est mon berger: je ne manquerai de rien."))
				.andExpect(jsonPath("$.verses[2].text").value(
						"Il restaure mon âme,\nIl me conduit dans les sentiers de la justice,\nA cause de son nom."))
				// The space YouVersion puts after the verse number is not part of the text.
				.andExpect(jsonPath("$.verses[3].text").value(
						"Quand je marche dans la vallée de l’ombre de la mort,\nJe ne crains aucun mal, car tu es avec moi:\nTa houlette et ton bâton me rassurent."));
	}

	@Test
	void keepsAVerseWhoseTextContinuesInAnotherParagraph() throws Exception {
		givenVersion(96);
		when(apiClient.fetchPassage(96, "PSA.23")).thenReturn(fixture("passage-96-psa-23.json"));

		mockMvc.perform(get("/api/bibles/96/passages").param("book", "PSA").param("chapter", "23"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(6))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[3].number").value(4));
	}

	@Test
	void returnsTheCopyrightOfTheVersionWhenYouVersionGivesOne() throws Exception {
		when(apiClient.fetchBible(93)).thenReturn(
				"{\"id\":93,\"title\":\"Bible Segond 1910\",\"copyright\":\"Domaine public\",\"promotional_content\":null}");
		when(apiClient.fetchPassage(93, "JHN.3.16")).thenReturn(fixture("passage-93-jhn-3-16.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "16"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.copyright").value("Domaine public"));
	}

	@Test
	void fallsBackToThePromotionalContentWhenThereIsNoCopyright() throws Exception {
		when(apiClient.fetchBible(93)).thenReturn(
				"{\"id\":93,\"title\":\"Bible Segond 1910\",\"copyright\":null,\"promotional_content\":\"Lisez la Bible\"}");
		when(apiClient.fetchPassage(93, "JHN.3.16")).thenReturn(fixture("passage-93-jhn-3-16.json"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "16"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.copyright").value("Lisez la Bible"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "XXX", "jhn", "JHN.3", "", "../x" })
	void refusesAnUnknownBookBeforeAnyExternalCall(String book) throws Exception {
		mockMvc.perform(get("/api/bibles/93/passages").param("book", book).param("chapter", "3"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Référence biblique invalide."));

		verifyNoInteractions(apiClient);
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "abc", "3.5", "999", "", "3&x=1" })
	void refusesAnInvalidChapterBeforeAnyExternalCall(String chapter) throws Exception {
		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", chapter))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Référence biblique invalide."));

		verifyNoInteractions(apiClient);
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "18-16", "a", "1-", "-3", "1,2", "1-2-3", "1.2", "16-18&x=1", "", " ", "9999" })
	void refusesMalformedVersesBeforeAnyExternalCall(String verses) throws Exception {
		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", verses))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Référence biblique invalide."));

		verifyNoInteractions(apiClient);
	}

	@Test
	void refusesAMissingBookOrChapterBeforeAnyExternalCall() throws Exception {
		mockMvc.perform(get("/api/bibles/93/passages").param("chapter", "3")).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN")).andExpect(status().isBadRequest());

		verifyNoInteractions(apiClient);
	}

	@Test
	void answers404WithoutAnyExternalCallWhenTheVersionIsNotAllowed() throws Exception {
		mockMvc.perform(get("/api/bibles/1/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cette version de la Bible n'est pas disponible."));

		verifyNoInteractions(apiClient);
	}

	@Test
	void answers404WhenThePassageDoesNotExist() throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "JHN.3.99")).thenThrow(new PassageNotFoundException("JHN.3.99"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3")
				.param("verses", "99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Ce passage est introuvable."));
	}

	@Test
	void answers502WhenTheSourceIsUnavailable() throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "JHN.3")).thenThrow(new BibleSourceUnavailableException("timeout"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.message").value(
						"La source des versions de la Bible est indisponible. Réessayez plus tard."));
	}

	@Test
	void answers502WhenTheBibleMetadataIsUnavailable() throws Exception {
		when(apiClient.fetchBible(93)).thenThrow(new BibleSourceUnavailableException("HTTP 500"));

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isBadGateway());
	}

	@ParameterizedTest
	@ValueSource(strings = { "<html>oops</html>", "{\"error\":\"quota\"}", "{\"content\":\"texte sans marqueur\"}",
			"{\"content\":\"<div><div class=\\\"p\\\">pas de verset</div></div>\"}" })
	void answers502WhenThePassageAnswerIsUnusable(String body) throws Exception {
		givenVersion(93);
		when(apiClient.fetchPassage(93, "JHN.3")).thenReturn(body);

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isBadGateway());
	}

	@Test
	void answers502WhenTheBibleHasNoTitle() throws Exception {
		when(apiClient.fetchBible(93)).thenReturn("{\"id\":93}");

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isBadGateway());
	}

	@Test
	void answers400WhenTheVersionIsNotANumber() throws Exception {
		mockMvc.perform(get("/api/bibles/abc/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(apiClient);
	}

	@Test
	void answers502WhenTheBibleMetadataIsUnusable() throws Exception {
		when(apiClient.fetchBible(93)).thenReturn("<html>oops</html>");

		mockMvc.perform(get("/api/bibles/93/passages").param("book", "JHN").param("chapter", "3"))
				.andExpect(status().isBadGateway());
	}
}
