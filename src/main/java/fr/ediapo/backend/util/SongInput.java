package fr.ediapo.backend.util;

import fr.ediapo.backend.exception.InvalidSongNumberException;
import fr.ediapo.backend.exception.InvalidSongTypeException;
import fr.ediapo.backend.exception.InvalidVerseSelectionException;
import fr.ediapo.backend.model.dto.SongType;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** Validation of the song number, songbook and verse selection, shared by the songs API and chant étapes. */
public final class SongInput {

	// The songbook goes in the type parameter, so the number is digits only ("FF22" is refused).
	private static final Pattern VALID_NUMBER = Pattern.compile("\\d{1,10}");
	// Verse numbers separated by commas ("1,3"): a list, not a range.
	private static final Pattern VALID_VERSES = Pattern.compile("[1-9]\\d{0,2}(,[1-9]\\d{0,2}){0,29}");

	private SongInput() {
	}

	public static String number(String number) {
		if (number == null || !VALID_NUMBER.matcher(number).matches()) {
			throw new InvalidSongNumberException(number == null ? "" : number);
		}
		return number;
	}

	/** @param verses comma-separated verse numbers, or null for all verses */
	public static List<Integer> verses(String verses) {
		if (verses == null) {
			return List.of();
		}
		if (!VALID_VERSES.matcher(verses).matches()) {
			throw new InvalidVerseSelectionException(verses);
		}
		return Arrays.stream(verses.split(",")).map(Integer::valueOf).distinct().toList();
	}

	public static SongType type(String type) {
		return Arrays.stream(SongType.values())
				.filter(candidate -> candidate.name().equals(type))
				.findFirst()
				.orElseThrow(() -> new InvalidSongTypeException(type));
	}
}
