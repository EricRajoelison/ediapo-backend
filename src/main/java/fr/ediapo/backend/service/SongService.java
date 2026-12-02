package fr.ediapo.backend.service;

import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;

public interface SongService {

	/**
	 * @throws SongNotFoundException when the song does not exist
	 * @throws SongSourceUnavailableException when the song source cannot be reached
	 */
	SongDTO getSong(SongType type, String number);
}
