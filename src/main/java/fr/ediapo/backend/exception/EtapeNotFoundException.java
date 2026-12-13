package fr.ediapo.backend.exception;

/** No étape with this id in this diapo. */
public class EtapeNotFoundException extends RuntimeException {

	public EtapeNotFoundException(String reference) {
		super("Étape not found: " + reference);
	}
}
