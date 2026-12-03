package fr.ediapo.backend.exception;

public class BibleSourceUnavailableException extends RuntimeException {

	public BibleSourceUnavailableException(String message) {
		super(message);
	}

	public BibleSourceUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
