package fr.ediapo.backend.model.dto;

/** Error body; {@code message} is user-facing French text. */
public record ErrorResponse(String message) {
}
