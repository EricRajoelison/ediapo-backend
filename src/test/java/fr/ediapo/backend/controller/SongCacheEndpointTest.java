package fr.ediapo.backend.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Own class with a fresh context per test: the cache lives as long as the song source bean. */
@WebMvcTest(SongController.class)
@Import({ SongServiceImpl.class, FihiranaSongSource.class })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SongCacheEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FihiranaPageClient pageClient;

	private static String fixture(String name) throws IOException {
		return new ClassPathResource("fihirana/" + name).getContentAsString(StandardCharsets.UTF_8);
	}

	@Test
	void callsFihiranaOnlyOnceForTwoIdenticalRequests() throws Exception {
		when(pageClient.fetchResultPage("1")).thenReturn(fixture("song-1.html"));

		mockMvc.perform(get("/api/songs/1")).andExpect(status().isOk());
		mockMvc.perform(get("/api/songs/1")).andExpect(status().isOk());

		verify(pageClient, times(1)).fetchResultPage("1");
	}

	@Test
	void treatsAnotherVerseSelectionOfTheSameSongAsAnotherRequest() throws Exception {
		when(pageClient.fetchResultPage("427")).thenReturn(fixture("song-1.html"));
		when(pageClient.fetchResultPage("427:1-2")).thenReturn(fixture("song-427-verses-1-2.html"));

		mockMvc.perform(get("/api/songs/427")).andExpect(status().isOk());
		mockMvc.perform(get("/api/songs/427").param("verses", "1,2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verses.length()").value(2));
		mockMvc.perform(get("/api/songs/427").param("verses", "1,2")).andExpect(status().isOk());

		verify(pageClient, times(1)).fetchResultPage("427");
		verify(pageClient, times(1)).fetchResultPage("427:1-2");
	}

	@Test
	void doesNotKeepAFailureSoTheNextRequestTriesTheSiteAgain() throws Exception {
		when(pageClient.fetchResultPage("1"))
				.thenThrow(new SongSourceUnavailableException("timeout"))
				.thenReturn(fixture("song-1.html"));

		mockMvc.perform(get("/api/songs/1")).andExpect(status().isBadGateway());
		mockMvc.perform(get("/api/songs/1")).andExpect(status().isOk());

		verify(pageClient, times(2)).fetchResultPage("1");
	}
}
