package fr.ediapo.backend.exception;

import fr.ediapo.backend.model.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class GlobalExceptionHandler {

	@ExceptionHandler(InvalidSongNumberException.class)
	ResponseEntity<ErrorResponse> invalidNumber() {
		return respond(HttpStatus.BAD_REQUEST, "Numéro de chant invalide.");
	}

	@ExceptionHandler(InvalidSongTypeException.class)
	ResponseEntity<ErrorResponse> invalidType() {
		return respond(HttpStatus.BAD_REQUEST, "Type de chant invalide.");
	}

	@ExceptionHandler(InvalidVerseSelectionException.class)
	ResponseEntity<ErrorResponse> invalidVerseSelection() {
		return respond(HttpStatus.BAD_REQUEST, "Sélection de strophes invalide.");
	}

	@ExceptionHandler(SongNotFoundException.class)
	ResponseEntity<ErrorResponse> notFound() {
		return respond(HttpStatus.NOT_FOUND, "Ce chant est introuvable.");
	}

	@ExceptionHandler(VerseNotFoundException.class)
	ResponseEntity<ErrorResponse> verseNotFound() {
		return respond(HttpStatus.NOT_FOUND, "Cette strophe est introuvable dans ce chant.");
	}

	@ExceptionHandler(SongSourceUnavailableException.class)
	ResponseEntity<ErrorResponse> sourceUnavailable() {
		return respond(HttpStatus.BAD_GATEWAY,
				"La source des chants est indisponible. Réessayez plus tard ou saisissez le chant à la main.");
	}

	@ExceptionHandler(InvalidBibleLanguageException.class)
	ResponseEntity<ErrorResponse> invalidBibleLanguage() {
		return respond(HttpStatus.BAD_REQUEST, "Langue de Bible invalide : choisissez fr ou mg.");
	}

	@ExceptionHandler(InvalidBibleReferenceException.class)
	ResponseEntity<ErrorResponse> invalidBibleReference() {
		return respond(HttpStatus.BAD_REQUEST, "Référence biblique invalide.");
	}

	@ExceptionHandler(BibleVersionNotAllowedException.class)
	ResponseEntity<ErrorResponse> bibleVersionNotAllowed() {
		return respond(HttpStatus.NOT_FOUND, "Cette version de la Bible n'est pas disponible.");
	}

	@ExceptionHandler(PassageNotFoundException.class)
	ResponseEntity<ErrorResponse> passageNotFound() {
		return respond(HttpStatus.NOT_FOUND, "Ce passage est introuvable.");
	}

	@ExceptionHandler(BibleSourceUnavailableException.class)
	ResponseEntity<ErrorResponse> bibleSourceUnavailable() {
		return respond(HttpStatus.BAD_GATEWAY,
				"La source des versions de la Bible est indisponible. Réessayez plus tard.");
	}

	private static ResponseEntity<ErrorResponse> respond(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(new ErrorResponse(message));
	}
}
