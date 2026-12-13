package fr.ediapo.backend.model.dto;

import tools.jackson.databind.JsonNode;

/** An étape as exposed by the API. {@code id} is its public identifier; {@code contenu} depends on the type. */
public record EtapeDTO(String id, String type, int position, JsonNode contenu) {
}
