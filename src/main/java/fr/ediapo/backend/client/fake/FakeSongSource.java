package fr.ediapo.backend.client.fake;

import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.VerseNotFoundException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import fr.ediapo.backend.model.dto.VerseDTO;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Made-up songs for working offline: active with the "dev" profile only. The texts are invented,
 * not taken from fihirana.org.
 */
@Component
@Profile("dev")
public class FakeSongSource implements SongSource {

	private record SongKey(SongType type, String number) {
	}

	private static final Map<SongKey, SongDTO> SONGS = Map.of(
			new SongKey(SongType.FIHIRANA, "1"),
			new SongDTO(SongType.FIHIRANA, "1", "Chant fictif n° 1", null, List.of(
					new VerseDTO(1, "Première strophe fictive\nPremière ligne\nDeuxième ligne"),
					new VerseDTO(2, "Deuxième strophe fictive\nPremière ligne\nDeuxième ligne"),
					new VerseDTO(3, "Troisième strophe fictive\nPremière ligne\nDeuxième ligne"))),
			new SongKey(SongType.FIHIRANA, "51"),
			new SongDTO(SongType.FIHIRANA, "51", "Chant fictif avec refrain",
					"Refrain fictif\nPremière ligne\nDeuxième ligne", List.of(
							new VerseDTO(1, "Première strophe fictive\nPremière ligne\nDeuxième ligne"),
							new VerseDTO(2, "Deuxième strophe fictive\nPremière ligne\nFiv : Refrain fictif sns..."))),
			new SongKey(SongType.ANTEMA, "5"),
			new SongDTO(SongType.ANTEMA, "5", "Antema fictif", null, List.of(
					new VerseDTO(1, "Texte fictif sans strophe numérotée\nPremière ligne\nDeuxième ligne"))));

	@Override
	public SongDTO findSong(SongType type, String number, List<Integer> verses) {
		SongDTO song = SONGS.get(new SongKey(type, number));
		if (song == null) {
			throw new SongNotFoundException(number);
		}
		if (verses.isEmpty()) {
			return song;
		}
		// Like fihirana.org: the verses come back in the order they were asked for.
		List<VerseDTO> selected = verses.stream()
				.map(requested -> song.verses().stream()
						.filter(verse -> verse.number() == requested)
						.findFirst()
						.orElseThrow(() -> new VerseNotFoundException(number, requested)))
				.toList();
		return new SongDTO(song.type(), song.number(), song.title(), song.refrain(), selected);
	}
}
