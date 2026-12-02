package fr.ediapo.backend.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.ediapo.backend.client.fake.FakeSongSource;
import fr.ediapo.backend.client.fihirana.FihiranaPageClient;
import fr.ediapo.backend.client.fihirana.FihiranaSongSource;
import fr.ediapo.backend.service.SongServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * With the "dev" profile the song source is the fake one. Both sources are imported on purpose:
 * only the profile decides which one is a bean, so a wrong profile fails the context.
 */
@WebMvcTest(SongController.class)
@ActiveProfiles("dev")
@Import({ SongServiceImpl.class, FihiranaSongSource.class, FakeSongSource.class })
class SongDevProfileEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FihiranaPageClient pageClient;

	@Test
	void answersFromFakeDataWithoutTouchingFihirana() throws Exception {
		mockMvc.perform(get("/api/songs/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("FIHIRANA"))
				.andExpect(jsonPath("$.number").value("1"))
				.andExpect(jsonPath("$.title").value("Chant fictif n° 1"))
				.andExpect(jsonPath("$.refrain").doesNotExist())
				.andExpect(jsonPath("$.verses.length()").value(3))
				.andExpect(jsonPath("$.verses[0].number").value(1));

		verifyNoInteractions(pageClient);
	}

	@Test
	void keepsOnlyTheSelectedVerses() throws Exception {
		mockMvc.perform(get("/api/songs/1").param("verses", "1,3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(2))
				.andExpect(jsonPath("$.verses[0].number").value(1))
				.andExpect(jsonPath("$.verses[1].number").value(3));
	}

	@Test
	void returnsTheSelectedVersesInTheRequestedOrderLikeFihirana() throws Exception {
		mockMvc.perform(get("/api/songs/1").param("verses", "3,1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses[0].number").value(3))
				.andExpect(jsonPath("$.verses[1].number").value(1));
	}

	@Test
	void returns404ForAnUnknownSongOrVerse() throws Exception {
		mockMvc.perform(get("/api/songs/99999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Ce chant est introuvable."));
		mockMvc.perform(get("/api/songs/1").param("verses", "1,9"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cette strophe est introuvable dans ce chant."));
	}

	@Test
	void hasASongWithARefrainAndAnAntemaInASingleVerse() throws Exception {
		mockMvc.perform(get("/api/songs/51"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.refrain").isString());
		mockMvc.perform(get("/api/songs/5").param("type", "ANTEMA"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("ANTEMA"))
				.andExpect(jsonPath("$.verses.length()").value(1));
	}
}
