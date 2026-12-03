package fr.ediapo.backend.model.dto;

import java.util.List;

/**
 * A Bible passage read verse by verse. {@code reference} is the one YouVersion normalises (e.g. "Jean 3:16-18").
 * {@code copyright} is the version's copyright or promotional content, null when YouVersion gives none.
 */
public record PassageDTO(String reference, int versionId, String versionName, String copyright,
		List<PassageVerseDTO> verses) {
}
