package fr.ediapo.backend.controller;

import fr.ediapo.backend.exception.InvalidSongNumberException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import fr.ediapo.backend.service.SongService;
import fr.ediapo.backend.util.SongInput;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/songs")
public class SongController {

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
			@RequestParam(defaultValue = "FIHIRANA") String type,
			@RequestParam(required = false) String verses) {
		SongType songType = SongInput.type(type);
		SongInput.number(number);
		return ResponseEntity.ok(songService.getSong(songType, number, SongInput.verses(verses)));
	}
}
