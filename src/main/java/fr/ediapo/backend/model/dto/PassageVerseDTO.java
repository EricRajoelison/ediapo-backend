package fr.ediapo.backend.model.dto;

/**
 * One verse of a passage, with its chapter (a passage can span several). A poem keeps its lines separated by newlines
 * inside {@code text}.
 */
public record PassageVerseDTO(int chapter, int number, String text) {
}
