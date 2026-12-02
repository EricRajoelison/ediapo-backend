package fr.ediapo.backend.controller;

import fr.ediapo.backend.exception.InvalidSongNumberException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.service.SongService;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/songs")
public class SongController {

	private static final Pattern VALID_NUMBER = Pattern.compile("[A-Za-z0-9]{1,10}");

	private final SongService songService;

	SongController(SongService songService) {
		this.songService = songService;
	}

	@GetMapping({ "", "/" })
	ResponseEntity<SongDTO> getSongWithoutNumber() {
		throw new InvalidSongNumberException("");
	}

	@GetMapping("/{number}")
	ResponseEntity<SongDTO> getSong(@PathVariable String number) {
		if (!VALID_NUMBER.matcher(number).matches()) {
			throw new InvalidSongNumberException(number);
		}
		return ResponseEntity.ok(songService.getSongByNumber(number));
	}
}
