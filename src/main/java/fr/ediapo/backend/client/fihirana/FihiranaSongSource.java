package fr.ediapo.backend.client.fihirana;

import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.VerseDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/** Reads the "Resultat" part of the fihirana.org result page. */
@Component
public class FihiranaSongSource implements SongSource {

	private static final String RESULT_HEADING = "Resultat";
	// The site answers HTTP 200 with this title for an unknown number.
	private static final String NOT_FOUND_MARKER = "Cantique non trouvé";
	private static final Pattern SONG_HEADING = Pattern.compile("^(?<number>\\S+)\\s+-\\s+(?<title>.+)$");
	// Three digits at most: a longer leading number is not a verse number.
	private static final Pattern VERSE_START = Pattern.compile("^(?<number>\\d{1,3})\\.\\s+(?<text>.*)$",
			Pattern.DOTALL);
	private static final Pattern SOURCE_LINE_BREAK = Pattern.compile("[ \\t]*\\r?\\n\\s*");
	private static final Pattern LINE_EDGE_SPACES = Pattern.compile("[ \\t]*\\n[ \\t]*");
	private static final Pattern BLANK_LINE = Pattern.compile("\\n\\s*\\n");

	private final FihiranaPageClient pageClient;

	FihiranaSongSource(FihiranaPageClient pageClient) {
		this.pageClient = pageClient;
	}

	@Override
	public SongDTO findSong(String number) {
		Element result = findResultBlock(pageClient.fetchResultPage(number));
		Element heading = result.selectFirst("h4");
		Element lyrics = result.selectFirst("blockquote");
		if (heading == null || lyrics == null) {
			throw new SongSourceUnavailableException("Unexpected song block");
		}
		String headingText = normalise(heading.text());
		if (headingText.contains(NOT_FOUND_MARKER)) {
			throw new SongNotFoundException(number);
		}
		Matcher headingMatcher = SONG_HEADING.matcher(headingText);
		if (!headingMatcher.matches()) {
			throw new SongSourceUnavailableException("Unexpected song heading");
		}
		List<VerseDTO> verses = parseVerses(lyricsText(lyrics));
		if (verses.isEmpty()) {
			throw new SongSourceUnavailableException("No numbered verse found");
		}
		return new SongDTO(headingMatcher.group("number"), headingMatcher.group("title"), verses);
	}

	/** The block right after the "Resultat" heading; anything else on the page is ignored. */
	private static Element findResultBlock(String html) {
		return Jsoup.parse(html).select("h3").stream()
				.filter(h3 -> RESULT_HEADING.equals(h3.text().strip()))
				.map(Element::nextElementSibling)
				.filter(block -> block != null)
				.findFirst()
				.orElseThrow(() -> new SongSourceUnavailableException("No Resultat part in page"));
	}

	private static List<VerseDTO> parseVerses(String lyrics) {
		List<VerseDTO> verses = new ArrayList<>();
		for (String block : BLANK_LINE.split(lyrics.strip())) {
			Matcher verseMatcher = VERSE_START.matcher(block.strip());
			if (verseMatcher.matches()) {
				verses.add(new VerseDTO(Integer.parseInt(verseMatcher.group("number")),
						verseMatcher.group("text").strip()));
			}
		}
		return verses;
	}

	/**
	 * Only {@code <br>} breaks a line: line breaks in the HTML source are plain whitespace.
	 */
	private static String lyricsText(Element lyrics) {
		String html = SOURCE_LINE_BREAK.matcher(lyrics.html()).replaceAll(" ");
		String text = normalise(Jsoup.parseBodyFragment(html).body().wholeText());
		return LINE_EDGE_SPACES.matcher(text).replaceAll("\n");
	}

	private static String normalise(String text) {
		return text.replace("\r\n", "\n").replace('\r', '\n').replace(' ', ' ');
	}
}
