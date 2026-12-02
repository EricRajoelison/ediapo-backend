package fr.ediapo.backend.song;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = SongController.class)
class SongExceptionHandler {

	@ExceptionHandler(InvalidSongNumberException.class)
	ResponseEntity<ErrorResponse> invalidNumber() {
		return respond(HttpStatus.BAD_REQUEST, "Numéro de chant invalide.");
	}

	@ExceptionHandler(SongNotFoundException.class)
	ResponseEntity<ErrorResponse> notFound() {
		return respond(HttpStatus.NOT_FOUND, "Ce chant est introuvable.");
	}

	@ExceptionHandler(SongSourceUnavailableException.class)
	ResponseEntity<ErrorResponse> sourceUnavailable() {
		return respond(HttpStatus.BAD_GATEWAY,
				"La source des chants est indisponible. Réessayez plus tard ou saisissez le chant à la main.");
	}

	private static ResponseEntity<ErrorResponse> respond(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(new ErrorResponse(message));
	}
}
