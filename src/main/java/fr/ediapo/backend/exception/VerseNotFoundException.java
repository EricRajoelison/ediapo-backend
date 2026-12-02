package fr.ediapo.backend.exception;

public class VerseNotFoundException extends RuntimeException {

	public VerseNotFoundException(String number, int verse) {
		super("Verse " + verse + " not found in song " + number);
	}
}
