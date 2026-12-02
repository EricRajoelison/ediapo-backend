package fr.ediapo.backend.song;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/** Reads the "Resultat" part of the fihirana.org result page. */
@Component
class FihiranaSongSource implements SongSource {

	private static final Pattern HEADING = Pattern.compile("^(\\S+)\\s+-\\s+(.+)$");
	private static final Pattern VERSE_START = Pattern.compile("^(\\d+)\\.\\s+(.*)$", Pattern.DOTALL);

	// The site answers HTTP 200 with this title for an unknown number.
	private static final String NOT_FOUND_MARKER = "Cantique non trouvé";

	private final FihiranaPageClient pageClient;

	FihiranaSongSource(FihiranaPageClient pageClient) {
		this.pageClient = pageClient;
	}

	@Override
	public Song findSong(String number) {
		Document page = Jsoup.parse(pageClient.fetchResultPage(number));
		Element heading = page.selectFirst("h4");
		Element lyrics = page.selectFirst("blockquote");
		if (heading == null || lyrics == null) {
			throw new SongSourceUnavailableException("Unexpected page content");
		}
		Matcher matcher = HEADING.matcher(heading.text().strip());
		if (!matcher.matches()) {
			throw new SongSourceUnavailableException("Unexpected song heading");
		}
		if (matcher.group(2).contains(NOT_FOUND_MARKER)) {
			throw new SongNotFoundException(number);
		}
		return new Song(matcher.group(1), matcher.group(2), parseVerses(lyrics.wholeText()));
	}

	private static List<Verse> parseVerses(String lyrics) {
		List<Verse> verses = new ArrayList<>();
		for (String block : lyrics.strip().split("\\n\\s*\\n")) {
			Matcher matcher = VERSE_START.matcher(block.strip());
			if (matcher.matches()) {
				verses.add(new Verse(Integer.parseInt(matcher.group(1)), matcher.group(2).strip()));
			}
		}
		return verses;
	}
}
