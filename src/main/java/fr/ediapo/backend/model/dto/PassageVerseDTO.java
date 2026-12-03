package fr.ediapo.backend.model.dto;

/** One verse of a passage. A poem keeps its lines separated by newlines inside {@code text}. */
public record PassageVerseDTO(int number, String text) {
}
