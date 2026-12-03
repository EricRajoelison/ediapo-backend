package fr.ediapo.backend.exception;

public class InvalidBibleLanguageException extends RuntimeException {

	public InvalidBibleLanguageException(String language) {
		super("Invalid Bible language: " + language);
	}
}
