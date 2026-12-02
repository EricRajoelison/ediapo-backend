package fr.ediapo.backend.song;

import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/songs")
class SongController {

	private static final Pattern VALID_NUMBER = Pattern.compile("[A-Za-z0-9]{1,10}");

	private final SongSource songSource;

	SongController(SongSource songSource) {
		this.songSource = songSource;
	}

	@GetMapping({ "", "/" })
	Song getSongWithoutNumber() {
		throw new InvalidSongNumberException("");
	}

	@GetMapping("/{number}")
	Song getSong(@PathVariable String number) {
		if (!VALID_NUMBER.matcher(number).matches()) {
			throw new InvalidSongNumberException(number);
		}
		return songSource.findSong(number);
	}
}
