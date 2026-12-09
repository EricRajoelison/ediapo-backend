package fr.ediapo.backend.exception;

/** The reorder list is not exactly the diapo's étapes. */
public class InvalidEtapeOrderException extends RuntimeException {

	public InvalidEtapeOrderException(String reason) {
		super("Invalid étape order: " + reason);
	}
}
