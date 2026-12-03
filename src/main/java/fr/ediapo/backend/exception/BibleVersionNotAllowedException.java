package fr.ediapo.backend.exception;

public class BibleVersionNotAllowedException extends RuntimeException {

	public BibleVersionNotAllowedException(int versionId) {
		super("Bible version not allowed: " + versionId);
	}
}
