package fr.ediapo.backend.exception;

public class InvalidSongNumberException extends RuntimeException {

	public InvalidSongNumberException(String number) {
		super("Invalid song number: " + number);
	}
}
