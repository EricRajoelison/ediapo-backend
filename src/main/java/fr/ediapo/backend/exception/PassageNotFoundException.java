package fr.ediapo.backend.exception;

public class PassageNotFoundException extends RuntimeException {

	public PassageNotFoundException(String passage) {
		super("Bible passage not found: " + passage);
	}
}
