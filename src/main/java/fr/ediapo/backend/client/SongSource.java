package fr.ediapo.backend.client;

import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;

/** Where songs come from. Single entry point so the source can be swapped. */
public interface SongSource {

	/**
	 * @param number digits only, within the songbook named by {@code type}
	 * @throws SongNotFoundException when the song does not exist
	 * @throws SongSourceUnavailableException when the source cannot be reached
	 */
	SongDTO findSong(SongType type, String number);
}
