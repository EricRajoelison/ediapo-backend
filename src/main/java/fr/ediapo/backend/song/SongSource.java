package fr.ediapo.backend.song;

/** Where songs come from. Single entry point so the source can be swapped. */
public interface SongSource {

	/**
	 * @throws SongNotFoundException when the song does not exist
	 * @throws SongSourceUnavailableException when the source cannot be reached
	 */
	Song findSong(String number);
}
