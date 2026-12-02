package fr.ediapo.backend.client;

import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.exception.VerseNotFoundException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import java.util.List;

/** Where songs come from. Single entry point so the source can be swapped. */
public interface SongSource {

	/**
	 * @param number digits only, within the songbook named by {@code type}
	 * @param verses numbers of the verses to keep, in order; empty for all of them
	 * @throws SongNotFoundException when the song does not exist
	 * @throws VerseNotFoundException when a selected verse does not exist in the song
	 * @throws SongSourceUnavailableException when the source cannot be reached
	 */
	SongDTO findSong(SongType type, String number, List<Integer> verses);
}
