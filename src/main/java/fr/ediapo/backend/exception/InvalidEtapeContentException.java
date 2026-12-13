package fr.ediapo.backend.exception;

/** The content of an étape is invalid for its type; {@code field} says which part. */
public class InvalidEtapeContentException extends RuntimeException {

	public enum Field { TEXTE, TITRE, PUCES, STROPHES }

	private final Field field;

	public InvalidEtapeContentException(Field field) {
		super("Invalid étape content: " + field);
		this.field = field;
	}

	public Field getField() {
		return field;
	}
}
