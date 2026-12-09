package fr.ediapo.backend.model.dto;

import java.util.List;

/** Body to reorder: the complete ordered list of the diapo's étape ids. */
public record EtapeOrderRequest(List<String> etapes) {
}
