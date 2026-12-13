package fr.ediapo.backend.exception;

/** The étape type is not one of the closed list. */
public class InvalidEtapeTypeException extends RuntimeException {

	public InvalidEtapeTypeException(String type) {
		super("Unknown étape type: " + type);
	}
}
