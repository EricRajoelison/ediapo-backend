package fr.ediapo.backend.exception;

public class InvalidSongTypeException extends RuntimeException {

	public InvalidSongTypeException(String type) {
		super("Invalid song type: " + type);
	}
}
