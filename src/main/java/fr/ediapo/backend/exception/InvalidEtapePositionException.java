package fr.ediapo.backend.exception;

/** Insert position outside 1..size+1. */
public class InvalidEtapePositionException extends RuntimeException {

	public InvalidEtapePositionException(int position) {
		super("Invalid étape position: " + position);
	}
}
