package fr.ediapo.backend.model.dto;

import java.util.List;

public record SongDTO(String number, String title, List<VerseDTO> verses) {
}
