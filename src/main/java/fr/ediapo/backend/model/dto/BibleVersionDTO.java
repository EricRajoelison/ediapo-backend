package fr.ediapo.backend.model.dto;

/** A Bible version a reading can use. {@code language} is the BCP 47 tag, e.g. "fr" or "mg". */
public record BibleVersionDTO(int id, String title, String abbreviation, String language) {
}
