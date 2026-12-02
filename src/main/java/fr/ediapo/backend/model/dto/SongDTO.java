package fr.ediapo.backend.model.dto;

import java.util.List;

public record SongDTO(SongType type, String number, String title, List<VerseDTO> verses) {
}
