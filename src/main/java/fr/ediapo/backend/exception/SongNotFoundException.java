package fr.ediapo.backend.exception;

public class SongNotFoundException extends RuntimeException {

	public SongNotFoundException(String number) {
		super("Song not found: " + number);
	}
}
