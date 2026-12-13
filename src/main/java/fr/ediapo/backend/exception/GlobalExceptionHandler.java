package fr.ediapo.backend.exception;

import fr.ediapo.backend.model.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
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

	@ExceptionHandler(DiapoNotFoundException.class)
	ResponseEntity<ErrorResponse> diapoNotFound() {
		return respond(HttpStatus.NOT_FOUND, "Cette diapo est introuvable.");
	}

	@ExceptionHandler(EtapeNotFoundException.class)
	ResponseEntity<ErrorResponse> etapeNotFound() {
		return respond(HttpStatus.NOT_FOUND, "Cette étape est introuvable.");
	}

	@ExceptionHandler(InvalidEtapeTypeException.class)
	ResponseEntity<ErrorResponse> invalidEtapeType() {
		return respond(HttpStatus.BAD_REQUEST, "Ce type d'étape est inconnu.");
	}

	@ExceptionHandler(EtapeTypeNotAvailableException.class)
	ResponseEntity<ErrorResponse> etapeTypeNotAvailable() {
		return respond(HttpStatus.BAD_REQUEST, "Ce type d'étape n'est pas encore disponible.");
	}

	@ExceptionHandler(InvalidEtapePositionException.class)
	ResponseEntity<ErrorResponse> invalidEtapePosition() {
		return respond(HttpStatus.BAD_REQUEST, "La position de l'étape est invalide.");
	}

	@ExceptionHandler(InvalidEtapeOrderException.class)
	ResponseEntity<ErrorResponse> invalidEtapeOrder() {
		return respond(HttpStatus.BAD_REQUEST,
				"La liste d'étapes doit contenir exactement toutes les étapes de la diapo, une seule fois.");
	}

	@ExceptionHandler(InvalidEtapeContentException.class)
	ResponseEntity<ErrorResponse> invalidEtapeContent(InvalidEtapeContentException exception) {
		String message = switch (exception.getField()) {
			case TEXTE -> "Le texte de l'étape est obligatoire.";
			case TITRE -> "Le titre de l'étape est obligatoire.";
			case PUCES -> "L'indicateur de liste à puces doit être vrai ou faux.";
			case STROPHES -> "Les strophes de l'étape sont invalides.";
		};
		return respond(HttpStatus.BAD_REQUEST, message);
	}

	/** The first violated rule wins; its message is the French text declared on the request record. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ErrorResponse> invalidRequest(MethodArgumentNotValidException exception) {
		String message = exception.getBindingResult().getAllErrors().stream()
				.map(error -> error.getDefaultMessage())
				.sorted()
				.findFirst()
				.orElse("Les données envoyées sont invalides.");
		return respond(HttpStatus.BAD_REQUEST, message);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ErrorResponse> unreadableBody() {
		return respond(HttpStatus.BAD_REQUEST,
				"Les données envoyées sont illisibles : vérifiez le format (par exemple la date AAAA-MM-JJ).");
	}

	private static ResponseEntity<ErrorResponse> respond(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(new ErrorResponse(message));
	}
}
