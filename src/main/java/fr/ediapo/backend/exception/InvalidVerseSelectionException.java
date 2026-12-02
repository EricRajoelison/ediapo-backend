package fr.ediapo.backend.exception;

public class InvalidVerseSelectionException extends RuntimeException {

	public InvalidVerseSelectionException(String verses) {
		super("Invalid verse selection: " + verses);
	}
}
