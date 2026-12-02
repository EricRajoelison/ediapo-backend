package fr.ediapo.backend.exception;

public class SongSourceUnavailableException extends RuntimeException {

	public SongSourceUnavailableException(String message) {
		super(message);
	}

	public SongSourceUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
