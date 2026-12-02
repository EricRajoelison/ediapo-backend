package fr.ediapo.backend.service;

import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.exception.VerseNotFoundException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import java.util.List;

public interface SongService {

	/**
	 * @param verses numbers of the verses to keep, in order; empty for all of them
	 * @throws SongNotFoundException when the song does not exist
	 * @throws VerseNotFoundException when a selected verse does not exist in the song
	 * @throws SongSourceUnavailableException when the song source cannot be reached
	 */
	SongDTO getSong(SongType type, String number, List<Integer> verses);
}
