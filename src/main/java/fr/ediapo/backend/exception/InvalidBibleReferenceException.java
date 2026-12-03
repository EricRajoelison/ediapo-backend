package fr.ediapo.backend.exception;

public class InvalidBibleReferenceException extends RuntimeException {

	public InvalidBibleReferenceException(String detail) {
		super("Invalid Bible reference: " + detail);
	}
}
