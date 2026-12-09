package fr.ediapo.backend.model.dto;

import tools.jackson.databind.JsonNode;

/** Body to add an étape. {@code position} is 1-based and optional (end of the diapo by default). */
public record EtapeRequest(String type, Integer position, JsonNode contenu) {
}
