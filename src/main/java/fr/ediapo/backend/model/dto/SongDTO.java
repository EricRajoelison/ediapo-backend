package fr.ediapo.backend.model.dto;

import java.util.List;

/** {@code refrain} is null when the song has none. */
public record SongDTO(SongType type, String number, String title, String refrain, List<VerseDTO> verses) {
}
