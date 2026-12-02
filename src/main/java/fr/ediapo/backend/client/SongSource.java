package fr.ediapo.backend.client;

import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.model.dto.SongDTO;

/** Where songs come from. Single entry point so the source can be swapped. */
public interface SongSource {

	/**
	 * @throws SongNotFoundException when the song does not exist
	 * @throws SongSourceUnavailableException when the source cannot be reached
	 */
	SongDTO findSong(String number);
}
