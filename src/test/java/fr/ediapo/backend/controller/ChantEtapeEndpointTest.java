package fr.ediapo.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.exception.VerseNotFoundException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import fr.ediapo.backend.model.dto.VerseDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Chant étapes through the endpoint on a throwaway PostgreSQL; only the songs source is replaced. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ChantEtapeEndpointTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SongSource songSource;

	private static final SongDTO SONG_51 = new SongDTO(SongType.FIHIRANA, "51", "Titre du chant", "Refrain du chant",
			List.of(new VerseDTO(1, "Strophe un"), new VerseDTO(3, "Strophe trois")));

	@BeforeEach
	void stubSource() {
		when(songSource.findSong(SongType.FIHIRANA, "51", List.of(1, 3))).thenReturn(SONG_51);
	}

	private String newDiapo() throws Exception {
		String response = mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"titre": "Culte", "liturgie": 1, "dateCulte": "2027-04-04", "couleurTheme": "#1E3A8A"}
						"""))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.lien");
	}

	private static String chant(String contenu) {
		return "{\"type\": \"chant\", \"contenu\": %s}".formatted(contenu);
	}

	private String addChant51(String lien) throws Exception {
		String response = mockMvc.perform(post("/api/diapos/" + lien + "/etapes")
				.contentType(MediaType.APPLICATION_JSON).content(chant("{\"numero\": \"51\", \"strophes\": [1, 3]}")))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.id");
	}

	@Test
	void addingASongCopiesNumberTitleRefrainAndChosenVerses() throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"numero\": \"51\", \"strophes\": [1, 3]}")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.type").value("chant"))
				.andExpect(jsonPath("$.contenu.numero").value("51"))
				.andExpect(jsonPath("$.contenu.titre").value("Titre du chant"))
				.andExpect(jsonPath("$.contenu.refrain").value("Refrain du chant"))
				.andExpect(jsonPath("$.contenu.strophes", hasSize(2)))
				.andExpect(jsonPath("$.contenu.strophes[1].numero").value(3))
				.andExpect(jsonPath("$.contenu.strophes[1].texte").value("Strophe trois"));
	}

	@Test
	void aSongWithoutRefrainHasANullRefrain() throws Exception {
		when(songSource.findSong(SongType.ANTEMA, "5", List.of())).thenReturn(
				new SongDTO(SongType.ANTEMA, "5", "Antema", null, List.of(new VerseDTO(1, "Texte"))));
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"type\": \"ANTEMA\", \"numero\": \"5\"}")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.contenu.type").value("ANTEMA"))
				.andExpect(jsonPath("$.contenu.refrain").value(nullValue()))
				.andExpect(jsonPath("$.contenu.strophes", hasSize(1)));
	}

	@Test
	void readingTheDiapoDoesNotCallTheSongsSourceAgain() throws Exception {
		String lien = newDiapo();
		addChant51(lien);
		clearInvocations(songSource);

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.etapes[0].contenu.strophes[0].texte").value("Strophe un"));

		verifyNoInteractions(songSource);
	}

	@Test
	void editedVerseTextIsReadBack() throws Exception {
		String lien = newDiapo();
		String id = addChant51(lien);

		mockMvc.perform(put("/api/diapos/" + lien + "/etapes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"contenu\": {\"strophes\": [{\"numero\": 1, \"texte\": \"Strophe corrigée\"},"
						+ " {\"numero\": 3, \"texte\": \"Strophe trois\"}]}}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contenu.strophes[0].texte").value("Strophe corrigée"));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes[0].contenu.strophes[0].texte").value("Strophe corrigée"))
				.andExpect(jsonPath("$.etapes[0].contenu.titre").value("Titre du chant"))
				.andExpect(jsonPath("$.etapes[0].contenu.refrain").value("Refrain du chant"))
				.andExpect(jsonPath("$.etapes[0].contenu.numero").value("51"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"strophes\": []}", "{}", "{\"strophes\": [{\"numero\": 1, \"texte\": \" \"}]}",
			"{\"strophes\": [{\"texte\": \"X\"}]}",
			"{\"strophes\": [{\"numero\": 1, \"texte\": \"A\"}, {\"numero\": 1, \"texte\": \"B\"}]}" })
	void invalidEditedVersesAreRefusedWith400(String contenu) throws Exception {
		String lien = newDiapo();
		String id = addChant51(lien);

		mockMvc.perform(put("/api/diapos/" + lien + "/etapes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"contenu\": " + contenu + "}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Les strophes de l'étape sont invalides."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"numero\": \"FF22\"}", "{\"numero\": \"\"}", "{}", "{\"numero\": \"1,2\"}" })
	void invalidSongNumberReturns400AndCreatesNothing(String contenu) throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant(contenu)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Numéro de chant invalide."));

		mockMvc.perform(get("/api/diapos/" + lien)).andExpect(jsonPath("$.etapes", hasSize(0)));
		verifyNoInteractions(songSource);
	}

	@ParameterizedTest
	@ValueSource(strings = { "[0]", "[\"a\"]", "[1000]", "\"1,3\"" })
	void invalidVerseSelectionReturns400AndCreatesNothing(String strophes) throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"numero\": \"51\", \"strophes\": " + strophes + "}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Sélection de strophes invalide."));

		mockMvc.perform(get("/api/diapos/" + lien)).andExpect(jsonPath("$.etapes", hasSize(0)));
		verifyNoInteractions(songSource);
	}

	@Test
	void invalidSongTypeReturns400() throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"type\": \"XYZ\", \"numero\": \"51\"}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Type de chant invalide."));
	}

	@Test
	void unknownSongReturns404AndCreatesNothing() throws Exception {
		when(songSource.findSong(any(), any(), any())).thenThrow(new SongNotFoundException("999"));
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"numero\": \"999\"}")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Ce chant est introuvable."));

		mockMvc.perform(get("/api/diapos/" + lien)).andExpect(jsonPath("$.etapes", hasSize(0)));
	}

	@Test
	void unknownVerseReturns404AndCreatesNothing() throws Exception {
		when(songSource.findSong(any(), any(), any())).thenThrow(new VerseNotFoundException("51", 9));
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"numero\": \"51\", \"strophes\": [9]}")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cette strophe est introuvable dans ce chant."));

		mockMvc.perform(get("/api/diapos/" + lien)).andExpect(jsonPath("$.etapes", hasSize(0)));
	}

	@Test
	void unavailableSourceReturns502AndCreatesNothing() throws Exception {
		when(songSource.findSong(any(), any(), any())).thenThrow(new SongSourceUnavailableException("down"));
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(chant("{\"numero\": \"51\"}")))
				.andExpect(status().isBadGateway());

		mockMvc.perform(get("/api/diapos/" + lien)).andExpect(jsonPath("$.etapes", hasSize(0)));
	}
}
