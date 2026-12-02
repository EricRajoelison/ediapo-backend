package fr.ediapo.backend.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SongController.class)
@Import({ SongServiceImpl.class, FihiranaSongSource.class })
// Cache off: these tests reuse a number with different pages. The cache has its own test class.
@TestPropertySource(properties = "ediapo.fihirana.cache-ttl=0s")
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
				.andExpect(jsonPath("$.type").value("FIHIRANA"))
				.andExpect(jsonPath("$.number").value("1"))
				.andExpect(jsonPath("$.title").value("Andriananahary masina indrindra!"))
				.andExpect(jsonPath("$.refrain").value(nullValue()))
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
	@ValueSource(strings = { "%20", "1,2", "1:2", "1%2F2", "abc%3Fx%3Dy", "12345678901", "FF22", "abc" })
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
	void numbersTheBlocksInOrderWhenNoVerseIsNumbered() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("no-numbered-verse.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(1))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value("Texte sans strophe numérotée\ndeuxième ligne"));
	}

	@Test
	void returns502InsteadOfAnEmptySongWhenTheLyricsAreEmpty() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("empty-lyrics.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isBadGateway());
	}

	@Test
	void readsAFihiranaFanampinySongWithTheFfPrefix() throws Exception {
		when(pageClient.fetchResultPage("FF22")).thenReturn(fixture("song-ff-22.html"));

		mockMvc.perform(get("/api/songs/22").param("type", "FIHIRANA_FANAMPINY"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("FIHIRANA_FANAMPINY"))
				.andExpect(jsonPath("$.number").value("22"))
				.andExpect(jsonPath("$.title").value("Tsy mendrika ahy"))
				.andExpect(jsonPath("$.verses.length()").value(3))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value(startsWith(
						"Tsy mendrika ahy mpanompo\nNy atao hoe")))
				.andExpect(jsonPath("$.verses[2].number").value(3));
	}

	@Test
	void readsAnAntemaWithTheAnPrefix() throws Exception {
		when(pageClient.fetchResultPage("AN5")).thenReturn(fixture("song-an-5.html"));

		mockMvc.perform(get("/api/songs/5").param("type", "ANTEMA"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("ANTEMA"))
				.andExpect(jsonPath("$.number").value("5"))
				.andExpect(jsonPath("$.title").value("Indro ny aron'ny mandanao"))
				.andExpect(jsonPath("$.verses.length()").value(1));
	}

	@Test
	void readsATsantaWithTheTsPrefixKeepingTheVerseAfterAHeadingLine() throws Exception {
		when(pageClient.fetchResultPage("TS2")).thenReturn(fixture("song-ts-2.html"));

		mockMvc.perform(get("/api/songs/2").param("type", "TSANTA"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("TSANTA"))
				.andExpect(jsonPath("$.number").value("2"))
				.andExpect(jsonPath("$.title").value("Jehovah no Mpiandry ahy"))
				.andExpect(jsonPath("$.verses.length()").value(7))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value("Jehovah no Mpiandry ahy?\nTsy hana-java-mahory aho."))
				.andExpect(jsonPath("$.verses[6].number").value(7))
				.andExpect(jsonPath("$.verses[6].text").value(endsWith(
						"hitoetra ao an-tranon'i Jehovah androlava aho.\nHisaorana anie ny Ray sy ny Zanaka,\n"
								+ "Ary ny Fanahy Masina;\nEny, hisaorana sy hankalazaina anie\n"
								+ "Andriamanitra mandraki-zay. Amen.")));
	}

	@Test
	void returnsTheRefrainOpenedByFivApartFromTheVerses() throws Exception {
		when(pageClient.fetchResultPage("51")).thenReturn(fixture("song-51.html"));

		mockMvc.perform(get("/api/songs/51"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.refrain").value(
						"Moa ho faly hianao\nKa hidera ny Mpamonjy\nIzay nanavotra aina anao ?"))
				.andExpect(jsonPath("$.verses.length()").value(5))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value(
						"Raha tonga anio ny Tompo\nAmin-kery lehibe,\nKa arahin'ny mpanompo\nSy anjely maro be !"))
				.andExpect(jsonPath("$.verses[1].number").value(2));
	}

	@Test
	void anUnnumberedFirstBlockStartsVerseOne() throws Exception {
		when(pageClient.fetchResultPage("3")).thenReturn(fixture("song-3.html"));

		mockMvc.perform(get("/api/songs/3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(3))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value(startsWith("Isaorana anie Andriamanitsika,\n")))
				.andExpect(jsonPath("$.verses[1].number").value(2))
				.andExpect(jsonPath("$.verses[2].number").value(3));
	}

	@ParameterizedTest
	@ValueSource(strings = { "FF", "fihirana_fanampiny", "AUTRE" })
	void returns400WithoutCallingTheSourceWhenTheTypeIsInvalid(String type) throws Exception {
		mockMvc.perform(get("/api/songs/22").param("type", type))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Type de chant invalide."));

		verifyNoInteractions(pageClient);
	}

	@Test
	void readsAnAbsurdlyLargeVerseNumberAsTextOfTheLastVerse() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("huge-verse-number.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(1))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value("Normal verse\n99999999999999. Huge"));
	}

	@Test
	void returnsOnlyTheSelectedVersesWithTheTitleUnchanged() throws Exception {
		when(pageClient.fetchResultPage("427:1-2")).thenReturn(fixture("song-427-verses-1-2.html"));

		mockMvc.perform(get("/api/songs/427").param("verses", "1,2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.number").value("427"))
				.andExpect(jsonPath("$.title").value("Ho vavolombelonao"))
				.andExpect(jsonPath("$.verses.length()").value(2))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[0].text").value(startsWith("Ho vavolombelonao\nN'aiza n'aiza no aleha\n")))
				.andExpect(jsonPath("$.verses[1].number").value(2))
				.andExpect(jsonPath("$.verses[1].text").value(endsWith("Alefaso, vonona aho.")));
	}

	@Test
	void keepsATitleEndingWithANumberInBracketsWhenNoVerseIsSelected() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("title-ending-with-number.html"));

		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Salamo (23)"));
	}

	@Test
	void keepsTheRefrainAndTheSnsReminderWhenVersesAreSelected() throws Exception {
		when(pageClient.fetchResultPage("51:1-3")).thenReturn(fixture("song-51-verses-1-3.html"));

		mockMvc.perform(get("/api/songs/51").param("verses", "1,3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Raha tonga anio ny Tompo"))
				.andExpect(jsonPath("$.refrain").value(
						"Moa ho faly hianao\nKa hidera ny Mpamonjy\nIzay nanavotra aina anao ?"))
				.andExpect(jsonPath("$.verses.length()").value(2))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[1].number").value(3))
				.andExpect(jsonPath("$.verses[1].text").value(endsWith(
						"No ho faly rahatrizay !\nFiv : Moa ho faly hianao sns...")));
	}

	@Test
	void returnsTheSelectedVersesInTheRequestedOrder() throws Exception {
		when(pageClient.fetchResultPage("427:2-1")).thenReturn(fixture("song-427-verses-2-1.html"));

		mockMvc.perform(get("/api/songs/427").param("verses", "2,1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Ho vavolombelonao"))
				.andExpect(jsonPath("$.verses[0].number").value(2))
				.andExpect(jsonPath("$.verses[1].number").value(1));
	}

	@Test
	void returns404WithFrenchMessageWhenASelectedVerseDoesNotExist() throws Exception {
		when(pageClient.fetchResultPage("427:1-9")).thenReturn(fixture("song-427-verses-1-9.html"));

		mockMvc.perform(get("/api/songs/427").param("verses", "1,9"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cette strophe est introuvable dans ce chant."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "0", "1-2", "1,", ",1", "1,,2", "a", "1;2", "1000", "1%2C2&x=y" })
	void returns400WithoutCallingTheSourceWhenTheVerseSelectionIsInvalid(String verses) throws Exception {
		mockMvc.perform(get("/api/songs/427").param("verses", verses))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Sélection de strophes invalide."));

		verifyNoInteractions(pageClient);
	}

	@Test
	void returns400WhenTheNumberIsMissing() throws Exception {
		mockMvc.perform(get("/api/songs/"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Numéro de chant invalide."));

		verifyNoInteractions(pageClient);
	}
}
