package fr.ediapo.backend.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ediapo.backend.client.fihirana.FihiranaPageClient;
import fr.ediapo.backend.client.fihirana.FihiranaSongSource;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.service.SongServiceImpl;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SongController.class)
@Import({ SongServiceImpl.class, FihiranaSongSource.class })
class SongEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	// The only thing replaced: the HTTP fetch of the fihirana.org result page.
	@MockitoBean
	private FihiranaPageClient pageClient;

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("fihirana/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	@Test
	void returnsNumberTitleAndNumberedVersesOfASimpleSong() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("song-1.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.number").value("1"))
				.andExpect(jsonPath("$.title").value("Andriananahary masina indrindra!"))
				.andExpect(jsonPath("$.verses.length()").value(5))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value(
						"Andriananahary masina indrindra!\nNy anjelinao izay mitoetra Aminao\n"
								+ "Mifamaly hoe : Masina indrindra\nAndriananahary, Telo Izay Iray."))
				.andExpect(jsonPath("$.verses[4].number").value(5));
	}

	@Test
	void returns404WithFrenchMessageWhenTheSongDoesNotExist() throws Exception {
		when(pageClient.fetchResultPage("99999")).thenReturn(fixture("not-found.html"));

		mockMvc.perform(get("/api/songs/99999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Ce chant est introuvable."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "%20", "1,2", "1:2", "1%2F2", "abc%3Fx%3Dy", "12345678901" })
	void returns400WithoutCallingTheSourceWhenTheNumberIsInvalid(String number) throws Exception {
		mockMvc.perform(get("/api/songs/" + number))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Numéro de chant invalide."));

		verifyNoInteractions(pageClient);
	}

	@Test
	void returns502WithFrenchMessageWhenTheSourceIsUnavailable() throws Exception {
		when(pageClient.fetchResultPage("1")).thenThrow(new SongSourceUnavailableException("timeout"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.message").value(
						"La source des chants est indisponible. Réessayez plus tard ou saisissez le chant à la main."));
	}

	@Test
	void returns502WhenThePageHasAnUnexpectedShape() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn("<html><body>maintenance</body></html>");

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isBadGateway());
	}

	@Test
	void readsOnlyTheResultatPartOfThePage() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("song-1-with-sidebar.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Andriananahary masina indrindra!"))
				.andExpect(jsonPath("$.verses.length()").value(5));
	}

	@Test
	void normalisesLineEndingsAndNonBreakingSpaces() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("song-1-crlf-nbsp.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses[0].text").value(
						"Andriananahary masina indrindra!\nNy anjelinao izay mitoetra Aminao\n"
								+ "Mifamaly hoe : Masina indrindra\nAndriananahary, Telo Izay Iray."));
	}

	@Test
	void returns404WhenTheNotFoundHeadingHasNoNumberPrefix() throws Exception {
		when(pageClient.fetchResultPage("99999")).thenReturn(fixture("not-found-other-heading.html"));

		mockMvc.perform(get("/api/songs/99999"))
				.andExpect(status().isNotFound());
	}

	@Test
	void returns502InsteadOfAnEmptySongWhenNoNumberedVerseIsFound() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("no-numbered-verse.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isBadGateway());
	}

	@Test
	void ignoresABlockWhoseVerseNumberIsAbsurdlyLarge() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("huge-verse-number.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(1))
				.andExpect(jsonPath("$.verses[0].number").value(1));
	}

	@Test
	void returns400WhenTheNumberIsMissing() throws Exception {
		mockMvc.perform(get("/api/songs/"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Numéro de chant invalide."));

		verifyNoInteractions(pageClient);
	}
}
