package fr.ediapo.backend.service;

import static fr.ediapo.backend.exception.InvalidEtapeContentException.Field.PUCES;
import static fr.ediapo.backend.exception.InvalidEtapeContentException.Field.TEXTE;
import static fr.ediapo.backend.exception.InvalidEtapeContentException.Field.TITRE;

import fr.ediapo.backend.exception.InvalidEtapeContentException;
import fr.ediapo.backend.model.dto.EtapeType;
import fr.ediapo.backend.util.TextUtil;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.json.JsonMapper;

/** Checks the content of an étape against its type and returns it normalized (known fields only, text stripped). */
final class EtapeContentValidator {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private EtapeContentValidator() {
	}

	static ObjectNode validate(EtapeType type, JsonNode contenu) {
		ObjectNode result = JSON.createObjectNode();
		switch (type) {
			case DECLARATION_FOI, PRIERE -> result.put("texte", text(contenu, "texte", TEXTE));
			case NOUVELLES -> {
				result.put("texte", text(contenu, "texte", TEXTE));
				result.put("puces", flag(contenu, "puces"));
			}
			case SLIDE_LIBRE -> {
				result.put("titre", text(contenu, "titre", TITRE));
				result.put("texte", text(contenu, "texte", TEXTE));
			}
			default -> throw new IllegalArgumentException("No content rules for " + type);
		}
		return result;
	}

	private static String text(JsonNode contenu, String name, InvalidEtapeContentException.Field field) {
		JsonNode node = contenu == null ? null : contenu.get(name);
		if (node == null || !node.isString()) {
			throw new InvalidEtapeContentException(field);
		}
		String value = TextUtil.stripEdges(node.asString());
		if (value.isEmpty()) {
			throw new InvalidEtapeContentException(field);
		}
		return value;
	}

	private static boolean flag(JsonNode contenu, String name) {
		JsonNode node = contenu == null ? null : contenu.get(name);
		if (node == null || node.isNull()) {
			return false;
		}
		if (!node.isBoolean()) {
			throw new InvalidEtapeContentException(PUCES);
		}
		return node.asBoolean();
	}
}
