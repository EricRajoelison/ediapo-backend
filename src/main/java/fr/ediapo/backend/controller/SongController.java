package fr.ediapo.backend.controller;

import fr.ediapo.backend.exception.InvalidSongNumberException;
import fr.ediapo.backend.exception.InvalidSongTypeException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import fr.ediapo.backend.service.SongService;
import java.util.Arrays;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/songs")
public class SongController {

	// The songbook goes in the type parameter, so the number is digits only ("FF22" is refused).
	private static final Pattern VALID_NUMBER = Pattern.compile("\\d{1,10}");

	private final SongService songService;

	SongController(SongService songService) {
		this.songService = songService;
	}

	@GetMapping({ "", "/" })
	ResponseEntity<SongDTO> getSongWithoutNumber() {
		throw new InvalidSongNumberException("");
	}

	@GetMapping("/{number}")
	ResponseEntity<SongDTO> getSong(@PathVariable String number,
			@RequestParam(defaultValue = "FIHIRANA") String type) {
		SongType songType = parseType(type);
		if (!VALID_NUMBER.matcher(number).matches()) {
			throw new InvalidSongNumberException(number);
		}
		return ResponseEntity.ok(songService.getSong(songType, number));
	}

	private static SongType parseType(String type) {
		return Arrays.stream(SongType.values())
				.filter(candidate -> candidate.name().equals(type))
				.findFirst()
				.orElseThrow(() -> new InvalidSongTypeException(type));
	}
}
