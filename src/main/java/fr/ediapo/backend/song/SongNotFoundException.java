package fr.ediapo.backend.song;

public class SongNotFoundException extends RuntimeException {

	public SongNotFoundException(String number) {
		super("Song not found: " + number);
	}
}
