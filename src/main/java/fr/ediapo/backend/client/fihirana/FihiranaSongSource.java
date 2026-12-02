package fr.ediapo.backend.client.fihirana;

import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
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
	private static final String NOT_FOUND_MARKER = "Cantique non trouvée";
	// "1 - Title" for the main songbook, "FF 22 - Title" for the others.
	private static final Pattern SONG_HEADING = Pattern
			.compile("^(?:[A-Z]{2}\\s*)?(?<number>\\d+)\\s+-\\s+(?<title>.+)$");
	// A line opening a numbered verse; a line before it in the block (e.g. "Salamo 23") is dropped.
	// Three digits at most: a longer leading number is not a verse number.
	private static final Pattern VERSE_START = Pattern.compile("^(?<number>\\d{1,3})\\.\\s+", Pattern.MULTILINE);
	private static final Pattern SOURCE_LINE_BREAK = Pattern.compile("[ \\t]*\\r?\\n\\s*");
	private static final Pattern LINE_EDGE_SPACES = Pattern.compile("[ \\t]*\\n[ \\t]*");
	private static final Pattern BLANK_LINE = Pattern.compile("\\n\\s*\\n");

	private final FihiranaPageClient pageClient;

	FihiranaSongSource(FihiranaPageClient pageClient) {
		this.pageClient = pageClient;
	}

	@Override
	public SongDTO findSong(SongType type, String number) {
		String siteNumber = sitePrefix(type) + number;
		Element result = findResultBlock(pageClient.fetchResultPage(siteNumber));
		Element heading = result.selectFirst("h4");
		Element lyrics = result.selectFirst("blockquote");
		if (heading == null || lyrics == null) {
			throw new SongSourceUnavailableException("Unexpected song block");
		}
		String headingText = normalise(heading.text());
		if (headingText.contains(NOT_FOUND_MARKER)) {
			throw new SongNotFoundException(siteNumber);
		}
		Matcher headingMatcher = SONG_HEADING.matcher(headingText);
		if (!headingMatcher.matches()) {
			throw new SongSourceUnavailableException("Unexpected song heading");
		}
		List<VerseDTO> verses = parseVerses(lyricsText(lyrics));
		if (verses.isEmpty()) {
			throw new SongSourceUnavailableException("Empty lyrics");
		}
		return new SongDTO(type, headingMatcher.group("number"), headingMatcher.group("title"), verses);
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

	/** How fihirana.org writes the number of a song from each songbook: FF22, AN5, TS2. */
	private static String sitePrefix(SongType type) {
		return switch (type) {
			case FIHIRANA -> "";
			case FIHIRANA_FANAMPINY -> "FF";
			case ANTEMA -> "AN";
			case TSANTA -> "TS";
		};
	}

	/**
	 * Numbered verses when the song has some (unnumbered blocks are then ignored); otherwise
	 * every block is a verse, numbered in order, as in most fihirana fanampiny and antema.
	 */
	private static List<VerseDTO> parseVerses(String lyrics) {
		List<String> blocks = BLANK_LINE.splitAsStream(lyrics.strip())
				.map(String::strip)
				.filter(block -> !block.isEmpty())
				.toList();
		List<VerseDTO> verses = new ArrayList<>();
		for (String block : blocks) {
			Matcher verseMatcher = VERSE_START.matcher(block);
			if (verseMatcher.find()) {
				verses.add(new VerseDTO(Integer.parseInt(verseMatcher.group("number")),
						block.substring(verseMatcher.end()).strip()));
			}
		}
		if (!verses.isEmpty()) {
			return verses;
		}
		for (int i = 0; i < blocks.size(); i++) {
			verses.add(new VerseDTO(i + 1, blocks.get(i)));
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
