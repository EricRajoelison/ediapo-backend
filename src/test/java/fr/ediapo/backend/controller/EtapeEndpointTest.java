package fr.ediapo.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

/** Text étapes and their order, through the endpoint on a throwaway PostgreSQL; no network. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class EtapeEndpointTest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

	@Autowired
	private MockMvc mockMvc;

	private String newDiapo() throws Exception {
		String response = mockMvc.perform(post("/api/diapos").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"titre": "Culte", "liturgie": 1, "dateCulte": "2027-04-04", "couleurTheme": "#1E3A8A"}
						"""))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.lien");
	}

	private static String etape(String type, String contenu) {
		return "{\"type\": \"%s\", \"contenu\": %s}".formatted(type, contenu);
	}

	private static String etapeAt(String type, int position, String contenu) {
		return "{\"type\": \"%s\", \"position\": %d, \"contenu\": %s}".formatted(type, position, contenu);
	}

	/** Adds an étape and returns its id. */
	private String add(String lien, String json) throws Exception {
		String response = mockMvc.perform(post("/api/diapos/" + lien + "/etapes")
				.contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.id");
	}

	private String addPriere(String lien, String texte) throws Exception {
		return add(lien, etape("priere", "{\"texte\": \"" + texte + "\"}"));
	}

	private static String order(String... ids) {
		return "{\"etapes\": [" + String.join(",", java.util.Arrays.stream(ids).map(i -> "\"" + i + "\"").toList())
				+ "]}";
	}

	@Test
	void eachTextTypeIsReadBackInAdditionOrder() throws Exception {
		String lien = newDiapo();
		add(lien, etape("declaration-foi", "{\"texte\": \"Je crois en Dieu\"}"));
		add(lien, etape("priere", "{\"texte\": \"Notre Père\"}"));
		add(lien, etape("nouvelles", "{\"texte\": \"Réunion jeudi\", \"puces\": true}"));
		add(lien, etape("slide-libre", "{\"titre\": \"Bienvenue\", \"texte\": \"Bon dimanche\"}"));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.etapes", hasSize(4)))
				.andExpect(jsonPath("$.etapes[0].type").value("declaration-foi"))
				.andExpect(jsonPath("$.etapes[0].position").value(1))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("Je crois en Dieu"))
				.andExpect(jsonPath("$.etapes[1].type").value("priere"))
				.andExpect(jsonPath("$.etapes[1].contenu.texte").value("Notre Père"))
				.andExpect(jsonPath("$.etapes[2].type").value("nouvelles"))
				.andExpect(jsonPath("$.etapes[2].position").value(3))
				.andExpect(jsonPath("$.etapes[2].contenu.texte").value("Réunion jeudi"))
				.andExpect(jsonPath("$.etapes[2].contenu.puces").value(true))
				.andExpect(jsonPath("$.etapes[3].type").value("slide-libre"))
				.andExpect(jsonPath("$.etapes[3].position").value(4))
				.andExpect(jsonPath("$.etapes[3].contenu.titre").value("Bienvenue"))
				.andExpect(jsonPath("$.etapes[3].contenu.texte").value("Bon dimanche"));
	}

	@Test
	void addingReturnsTheEtapeAndNewsBulletsDefaultToFalse() throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etape("nouvelles", "{\"texte\": \"Annonces\"}")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.type").value("nouvelles"))
				.andExpect(jsonPath("$.position").value(1))
				.andExpect(jsonPath("$.contenu.puces").value(false));
	}

	@Test
	void anEtapeWithAPositionIsInsertedThereAndOthersShiftDown() throws Exception {
		String lien = newDiapo();
		addPriere(lien, "A");
		addPriere(lien, "B");
		add(lien, etapeAt("priere", 2, "{\"texte\": \"Inséré\"}"));
		add(lien, etapeAt("priere", 1, "{\"texte\": \"Premier\"}"));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("Premier"))
				.andExpect(jsonPath("$.etapes[1].contenu.texte").value("A"))
				.andExpect(jsonPath("$.etapes[2].contenu.texte").value("Inséré"))
				.andExpect(jsonPath("$.etapes[3].contenu.texte").value("B"))
				.andExpect(jsonPath("$.etapes[3].position").value(4));
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1, 3 })
	void aPositionOutsideTheListIsRefused(int position) throws Exception {
		String lien = newDiapo();
		addPriere(lien, "A");

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etapeAt("priere", position, "{\"texte\": \"X\"}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("La position de l'étape est invalide."));
	}

	@Test
	void updatedContentIsVisibleOnNextRead() throws Exception {
		String lien = newDiapo();
		String id = addPriere(lien, "Avant");

		mockMvc.perform(put("/api/diapos/" + lien + "/etapes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"contenu\": {\"texte\": \"Après\"}}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contenu.texte").value("Après"));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes[0].id").value(id))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("Après"));
	}

	@Test
	void invalidContentIsRefusedInFrenchOnAddAndOnUpdate() throws Exception {
		String lien = newDiapo();

		for (String contenu : new String[] { "{\"texte\": \"   \"}", "{\"texte\": \"\\u2003\"}", "{}",
				"{\"texte\": 12}", "null" }) {
			mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
					.content(etape("priere", contenu)))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message").value("Le texte de l'étape est obligatoire."));
		}
		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\": \"priere\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Le texte de l'étape est obligatoire."));

		String id = addPriere(lien, "Valide");
		mockMvc.perform(put("/api/diapos/" + lien + "/etapes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"contenu\": {\"texte\": \"\"}}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Le texte de l'étape est obligatoire."));
		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes", hasSize(1)))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("Valide"));
	}

	@Test
	void aFreeSlideNeedsATitleAndNewsNeedABooleanBulletFlag() throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etape("slide-libre", "{\"texte\": \"Sans titre\"}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Le titre de l'étape est obligatoire."));
		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etape("nouvelles", "{\"texte\": \"X\", \"puces\": \"oui\"}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("L'indicateur de liste à puces doit être vrai ou faux."));
	}

	@Test
	void deletingRenumbersTheOthersWithoutGap() throws Exception {
		String lien = newDiapo();
		addPriere(lien, "A");
		String b = addPriere(lien, "B");
		addPriere(lien, "C");

		mockMvc.perform(delete("/api/diapos/" + lien + "/etapes/" + b)).andExpect(status().isNoContent());

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes", hasSize(2)))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("A"))
				.andExpect(jsonPath("$.etapes[0].position").value(1))
				.andExpect(jsonPath("$.etapes[1].contenu.texte").value("C"))
				.andExpect(jsonPath("$.etapes[1].position").value(2));
	}

	@Test
	void unknownEtapeIsNotFoundOnUpdateAndDelete() throws Exception {
		String lien = newDiapo();
		String other = addPriere(newDiapo(), "Ailleurs");

		for (String id : new String[] { UUID.randomUUID().toString(), "pas-un-uuid", other }) {
			mockMvc.perform(put("/api/diapos/" + lien + "/etapes/" + id).contentType(MediaType.APPLICATION_JSON)
					.content("{\"contenu\": {\"texte\": \"X\"}}"))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.message").value("Cette étape est introuvable."));
			mockMvc.perform(delete("/api/diapos/" + lien + "/etapes/" + id))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.message").value("Cette étape est introuvable."));
		}
	}

	@Test
	void unknownDiapoLinkIsNotFoundForEveryEtapeOperation() throws Exception {
		mockMvc.perform(post("/api/diapos/inconnu/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etape("priere", "{\"texte\": \"X\"}")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cette diapo est introuvable."));
		mockMvc.perform(delete("/api/diapos/inconnu/etapes/" + UUID.randomUUID())).andExpect(status().isNotFound());
		mockMvc.perform(put("/api/diapos/inconnu/etapes/ordre").contentType(MediaType.APPLICATION_JSON)
				.content(order())).andExpect(status().isNotFound());
	}

	@Test
	void reorderingWithTheCompleteListChangesTheOrder() throws Exception {
		String lien = newDiapo();
		String a = addPriere(lien, "A");
		String b = addPriere(lien, "B");
		String c = addPriere(lien, "C");

		mockMvc.perform(put("/api/diapos/" + lien + "/etapes/ordre").contentType(MediaType.APPLICATION_JSON)
				.content(order(c, a, b)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.etapes[0].id").value(c));

		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("C"))
				.andExpect(jsonPath("$.etapes[0].position").value(1))
				.andExpect(jsonPath("$.etapes[1].contenu.texte").value("A"))
				.andExpect(jsonPath("$.etapes[2].contenu.texte").value("B"))
				.andExpect(jsonPath("$.etapes[2].position").value(3));
	}

	@Test
	void anIncompleteDuplicatedOrForeignOrderListIsRefused() throws Exception {
		String lien = newDiapo();
		String a = addPriere(lien, "A");
		String b = addPriere(lien, "B");
		String foreign = addPriere(newDiapo(), "Ailleurs");

		for (String body : new String[] { order(a), order(a, a), order(a, b, b), order(a, foreign),
				order(a, b, foreign), order(a, "pas-un-uuid"), order(), "{}", "{\"etapes\": [null]}" }) {
			mockMvc.perform(put("/api/diapos/" + lien + "/etapes/ordre").contentType(MediaType.APPLICATION_JSON)
					.content(body))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message").value(
							"La liste d'étapes doit contenir exactement toutes les étapes de la diapo, une seule fois."));
		}
		mockMvc.perform(get("/api/diapos/" + lien))
				.andExpect(jsonPath("$.etapes[0].contenu.texte").value("A"))
				.andExpect(jsonPath("$.etapes[1].contenu.texte").value("B"));
	}

	@Test
	void anUnknownTypeIsRefused() throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etape("musique", "{\"texte\": \"X\"}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Ce type d'étape est inconnu."));
		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content("{\"contenu\": {\"texte\": \"X\"}}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Ce type d'étape est inconnu."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "chant", "lecture-biblique", "image" })
	void typesDeliveredByLaterTicketsAreNotYetAccepted(String type) throws Exception {
		String lien = newDiapo();

		mockMvc.perform(post("/api/diapos/" + lien + "/etapes").contentType(MediaType.APPLICATION_JSON)
				.content(etape(type, "{\"texte\": \"X\"}")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Ce type d'étape n'est pas encore disponible."));
		mockMvc.perform(get("/api/diapos/" + lien)).andExpect(jsonPath("$.etapes", hasSize(0)));
	}
}
