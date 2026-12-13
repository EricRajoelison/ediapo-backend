package fr.ediapo.backend.service;

import static fr.ediapo.backend.exception.InvalidEtapeContentException.Field.STROPHES;

import fr.ediapo.backend.exception.InvalidEtapeContentException;
import fr.ediapo.backend.exception.InvalidVerseSelectionException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import fr.ediapo.backend.model.dto.VerseDTO;
import fr.ediapo.backend.util.SongInput;
import fr.ediapo.backend.util.TextUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** Content of a chant étape: the song request on add, the copied song as stored, and edits of its verses. */
final class ChantEtapeContent {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ChantEtapeContent() {
	}

	/** What the client asks for when adding a chant: songbook (default FIHIRANA), number and chosen verses. */
	record Selection(SongType type, String number, List<Integer> verses) {
	}

	static Selection parseSelection(JsonNode contenu) {
		JsonNode typeNode = contenu == null ? null : contenu.get("type");
		SongType type = typeNode == null || typeNode.isNull() ? SongType.FIHIRANA : SongInput.type(asText(typeNode));
		JsonNode numberNode = contenu == null ? null : contenu.get("numero");
		String number = SongInput.number(numberNode == null || numberNode.isNull() ? "" : asText(numberNode));
		return new Selection(type, number, parseVerses(contenu == null ? null : contenu.get("strophes")));
	}

	private static List<Integer> parseVerses(JsonNode node) {
		if (node == null || node.isNull()) {
			return List.of();
		}
		if (!node.isArray()) {
			throw new InvalidVerseSelectionException(node.toString());
		}
		StringBuilder joined = new StringBuilder();
		for (JsonNode item : node) {
			if (!item.isIntegralNumber()) {
				throw new InvalidVerseSelectionException(item.toString());
			}
			joined.append(joined.isEmpty() ? "" : ",").append(item.asString());
		}
		return joined.isEmpty() ? List.of() : SongInput.verses(joined.toString());
	}

	/** The copy kept in the étape, so displaying the diapo needs no call to the songs source. */
	static ObjectNode copyOf(SongDTO song) {
		ObjectNode result = JSON.createObjectNode();
		result.put("type", song.type().name());
		result.put("numero", song.number());
		result.put("titre", song.title());
		result.put("refrain", song.refrain());
		ArrayNode strophes = result.putArray("strophes");
		for (VerseDTO verse : song.verses()) {
			strophes.addObject().put("numero", verse.number()).put("texte", verse.text());
		}
		return result;
	}

	/** Replaces the verses of the stored chant with the edited ones; number, title and refrain are kept. */
	static ObjectNode withEditedVerses(JsonNode stored, JsonNode edited) {
		JsonNode strophes = edited == null ? null : edited.get("strophes");
		if (strophes == null || !strophes.isArray() || strophes.isEmpty()) {
			throw new InvalidEtapeContentException(STROPHES);
		}
		ArrayNode cleaned = JSON.createArrayNode();
		Set<Integer> seen = new HashSet<>();
		for (JsonNode strophe : strophes) {
			JsonNode number = strophe.get("numero");
			JsonNode text = strophe.get("texte");
			if (number == null || !number.isIntegralNumber() || number.asInt() < 1 || !seen.add(number.asInt())
					|| text == null || !text.isString()) {
				throw new InvalidEtapeContentException(STROPHES);
			}
			String value = TextUtil.stripEdges(text.asString());
			if (value.isEmpty()) {
				throw new InvalidEtapeContentException(STROPHES);
			}
			cleaned.addObject().put("numero", number.asInt()).put("texte", value);
		}
		ObjectNode result = ((ObjectNode) stored).deepCopy();
		result.set("strophes", cleaned);
		return result;
	}

	private static String asText(JsonNode node) {
		return node.isString() || node.isNumber() ? node.asString() : node.toString();
	}
}
