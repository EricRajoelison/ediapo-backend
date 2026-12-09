package fr.ediapo.backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Full context on a throwaway PostgreSQL (real Flyway schema); no network. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class DiapoEndpointTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

	@Autowired
	private MockMvc mockMvc;

	private static String body(String titre, Object liturgie, String date, String couleur) {
		return """
				{"titre": "%s", "liturgie": %s, "dateCulte": "%s", "couleurTheme": "%s"}
				""".formatted(titre, liturgie, date, couleur);
	}

	private String create(String json) throws Exception {
		String response = mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.lien");
	}

	@Test
	void createdDiapoCanBeReadBackWithItsLink() throws Exception {
		String lien = create(body("Culte de Pâques", 2, "2027-04-04", "#1E3A8A"));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lien").value(lien))
				.andExpect(jsonPath("$.titre").value("Culte de Pâques"))
				.andExpect(jsonPath("$.liturgie").value(2))
				.andExpect(jsonPath("$.dateCulte").value("2027-04-04"))
				.andExpect(jsonPath("$.couleurTheme").value("#1E3A8A"))
				.andExpect(jsonPath("$.etapes", hasSize(0)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "   ", "\\u2003", "\\u00A0\\u2003" })
	void emptyTitleIsRefusedInFrench(String titre) throws Exception {
		mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content(body(titre, 1, "2027-04-04", "#1E3A8A")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Le titre est obligatoire."));
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, 5 })
	void liturgyOutsideOneToFourIsRefused(int liturgie) throws Exception {
		mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte", liturgie, "2027-04-04", "#1E3A8A")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("La liturgie doit être comprise entre 1 et 4."));
	}

	@Test
	void missingLiturgyIsRefused() throws Exception {
		mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte", null, "2027-04-04", "#1E3A8A")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("La liturgie est obligatoire."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "2027-13-45", "demain", "" })
	void invalidDateIsRefused(String date) throws Exception {
		mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte", 1, date, "#1E3A8A")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").isNotEmpty());
	}

	@ParameterizedTest
	@ValueSource(strings = { "rouge", "#12345", "#GGGGGG", "1E3A8A", "#1E3A8A00" })
	void invalidThemeColorIsRefused(String couleur) throws Exception {
		mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte", 1, "2027-04-04", couleur)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("La couleur du thème doit être au format #RRGGBB."));
	}

	@Test
	void malformedJsonIsRefused() throws Exception {
		mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON).content("{pas du json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").isNotEmpty());
	}

	@ParameterizedTest
	@CsvSource({ "#1E3A8A, #FFFFFF", "#000000, #FFFFFF", "#7F1D1D, #FFFFFF", "#FDE68A, #000000", "#FFFFFF, #000000",
			"#A7F3D0, #000000" })
	void textColorIsWhiteOnDarkThemesAndBlackOnLightOnes(String theme, String expectedText) throws Exception {
		String lien = create(body("Culte", 1, "2027-04-04", theme));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.couleurTheme").value(theme))
				.andExpect(jsonPath("$.couleurTexte").value(expectedText));
	}

	@Test
	void themeColorIsReturnedInUpperCase() throws Exception {
		String lien = create(body("Culte", 1, "2027-04-04", "#fde68a"));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.couleurTheme").value("#FDE68A"));
	}

	@Test
	void updatedFieldsAreVisibleOnNextRead() throws Exception {
		String lien = create(body("Culte", 1, "2027-04-04", "#1E3A8A"));

		mockMvc.perform(put("/api/diapos/" + lien).contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte de la Pentecôte", 4, "2027-05-23", "#FDE68A")))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.lien").value(lien))
				.andExpect(jsonPath("$.titre").value("Culte de la Pentecôte"))
				.andExpect(jsonPath("$.liturgie").value(4))
				.andExpect(jsonPath("$.dateCulte").value("2027-05-23"))
				.andExpect(jsonPath("$.couleurTheme").value("#FDE68A"))
				.andExpect(jsonPath("$.couleurTexte").value("#000000"));
	}

	@Test
	void lastSaveWins() throws Exception {
		String lien = create(body("Culte", 1, "2027-04-04", "#1E3A8A"));

		mockMvc.perform(put("/api/diapos/" + lien).contentType(MediaType.APPLICATION_JSON)
				.content(body("Première sauvegarde", 2, "2027-04-04", "#1E3A8A"))).andExpect(status().isOk());
		mockMvc.perform(put("/api/diapos/" + lien).contentType(MediaType.APPLICATION_JSON)
				.content(body("Seconde sauvegarde", 3, "2027-04-04", "#1E3A8A"))).andExpect(status().isOk());

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.titre").value("Seconde sauvegarde"))
				.andExpect(jsonPath("$.liturgie").value(3));
	}

	@Test
	void invalidUpdateIsRefusedAndLeavesTheDiapoUntouched() throws Exception {
		String lien = create(body("Culte", 1, "2027-04-04", "#1E3A8A"));

		mockMvc.perform(put("/api/diapos/" + lien).contentType(MediaType.APPLICATION_JSON)
				.content(body("", 9, "2027-04-04", "#1E3A8A")))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.titre").value("Culte"))
				.andExpect(jsonPath("$.liturgie").value(1));
	}

	@Test
	void unknownLinkIsNotFound() throws Exception {
		mockMvc.perform(get("/api/diapos/lien-qui-nexiste-pas"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cette diapo est introuvable."));
		mockMvc.perform(put("/api/diapos/lien-qui-nexiste-pas").contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte", 1, "2027-04-04", "#1E3A8A")))
				.andExpect(status().isNotFound());
	}

	@Test
	void linksAreLongDistinctAndNotSequential() throws Exception {
		String first = create(body("Culte 1", 1, "2027-04-04", "#1E3A8A"));
		String second = create(body("Culte 2", 1, "2027-04-11", "#1E3A8A"));

		// 128 random bits, URL-safe base64 without padding: 22 characters.
		assertThat(first).matches("[A-Za-z0-9_-]{22}");
		assertThat(second).matches("[A-Za-z0-9_-]{22}");
		assertThat(first).isNotEqualTo(second);
	}

	@Test
	void internalIdIsNeverExposedAndDiapoCannotBeReadByIt() throws Exception {
		String response = mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content(body("Culte", 1, "2027-04-04", "#1E3A8A")))
				.andReturn().getResponse().getContentAsString();

		assertThat(response).doesNotContain("\"id\"");
		mockMvc.perform(get("/api/diapos/1")).andExpect(status().isNotFound());
	}

	@Test
	void diaposCannotBeListed() throws Exception {
		mockMvc.perform(get("/api/diapos")).andExpect(status().is4xxClientError());
	}
}
