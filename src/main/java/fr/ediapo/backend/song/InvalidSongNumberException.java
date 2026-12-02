package fr.ediapo.backend.song;

public class InvalidSongNumberException extends RuntimeException {

	public InvalidSongNumberException(String number) {
		super("Invalid song number: " + number);
	}
}
