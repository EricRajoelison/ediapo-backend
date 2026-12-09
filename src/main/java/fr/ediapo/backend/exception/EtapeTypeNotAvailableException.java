package fr.ediapo.backend.exception;

/** Known type, but not accepted yet (delivered by a later ticket). */
public class EtapeTypeNotAvailableException extends RuntimeException {

	public EtapeTypeNotAvailableException(String type) {
		super("Étape type not delivered yet: " + type);
	}
}
