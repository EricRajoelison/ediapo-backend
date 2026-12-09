package fr.ediapo.backend.model.dto;

import tools.jackson.databind.JsonNode;

/** Body to replace the content of an étape. */
public record EtapeContentRequest(JsonNode contenu) {
}
