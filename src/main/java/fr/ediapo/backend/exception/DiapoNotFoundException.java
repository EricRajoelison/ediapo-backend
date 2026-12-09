package fr.ediapo.backend.exception;

public class DiapoNotFoundException extends RuntimeException {

	public DiapoNotFoundException(String lien) {
		super("No diapo for link: " + lien);
	}
}
