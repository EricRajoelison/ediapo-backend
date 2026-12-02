package fr.ediapo.backend.client.fihirana;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import fr.ediapo.backend.client.SongSource;
import fr.ediapo.backend.exception.SongNotFoundException;
import fr.ediapo.backend.exception.SongSourceUnavailableException;
import fr.ediapo.backend.exception.VerseNotFoundException;
import fr.ediapo.backend.model.dto.SongDTO;
import fr.ediapo.backend.model.dto.SongType;
import fr.ediapo.backend.model.dto.VerseDTO;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Reads the "Resultat" part of the fihirana.org result page. Replaced by the fake source in "dev". */
@Component
@Profile("!dev")
public class FihiranaSongSource implements SongSource {

	private static final String RESULT_HEADING = "Resultat";
	// The site answers HTTP 200 with this title for an unknown number.
	private static final String NOT_FOUND_MARKER = "Cantique non trouvé";
	// A selected verse that does not exist comes back as "9. Non trouvé", still with HTTP 200.
	private static final String VERSE_NOT_FOUND_TEXT = "Non trouvé";
	// "1 - Title" for the main songbook, "FF 22 - Title" for the others.
	private static final Pattern SONG_HEADING = Pattern
			.compile("^(?:[A-Z]{2}\\s*)?(?<number>\\d+)\\s+-\\s+(?<title>.+)$");
	// With a verse selection the site appends it to the title: "427 - Title (1-2)".
	private static final Pattern SELECTION_SUFFIX = Pattern.compile("\\s+\\([\\d-]+\\)$");
	// A line opening a numbered verse; a line before it in the block (e.g. "Salamo 23") is dropped.
	// Three digits at most: a longer leading number is not a verse number.
	private static final Pattern VERSE_START = Pattern.compile("^(?<number>\\d{1,3})\\.\\s+", Pattern.MULTILINE);
	// The refrain block opens with "Fiv :" (fiverenany).
	private static final Pattern REFRAIN_START = Pattern.compile("^Fiv\\s*:\\s*", Pattern.CASE_INSENSITIVE);
	private static final Pattern SOURCE_LINE_BREAK = Pattern.compile("[ \\t]*\\r?\\n\\s*");
	private static final Pattern LINE_EDGE_SPACES = Pattern.compile("[ \\t]*\\n[ \\t]*");
	private static final Pattern BLANK_LINE = Pattern.compile("\\n\\s*\\n");

	// Upper bound on the entries kept; a key is a song number plus a verse selection.
	private static final int CACHE_MAX_SIZE = 500;

	private final FihiranaPageClient pageClient;
	// Successful answers only: a failure is never kept, so the next request tries the site again.
	private final Cache<String, SongDTO> cache;

	FihiranaSongSource(FihiranaPageClient pageClient,
			@Value("${ediapo.fihirana.cache-ttl:10m}") Duration cacheTtl) {
		this.pageClient = pageClient;
		this.cache = Caffeine.newBuilder().expireAfterWrite(cacheTtl).maximumSize(CACHE_MAX_SIZE).build();
	}

	/** Two identical requests close in time reach fihirana.org once. */
	@Override
	public SongDTO findSong(SongType type, String number, List<Integer> verses) {
		String siteNumber = sitePrefix(type) + number;
		return cache.get(siteNumber + siteSelection(verses), request -> readSong(type, siteNumber, request, verses));
	}

	private SongDTO readSong(SongType type, String siteNumber, String request, List<Integer> verses) {
		Element result = findResultBlock(pageClient.fetchResultPage(request));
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
		Lyrics parsed = parseLyrics(lyricsText(lyrics));
		if (parsed.verses().isEmpty()) {
			throw new SongSourceUnavailableException("Empty lyrics");
		}
		if (!verses.isEmpty()) {
			parsed.verses().stream()
					.filter(verse -> VERSE_NOT_FOUND_TEXT.equals(verse.text()))
					.findFirst()
					.ifPresent(verse -> {
						throw new VerseNotFoundException(siteNumber, verse.number());
					});
		}
		String title = headingMatcher.group("title");
		if (!verses.isEmpty()) {
			title = SELECTION_SUFFIX.matcher(title).replaceFirst("");
		}
		return new SongDTO(type, headingMatcher.group("number"), title,
				parsed.refrain(), parsed.verses());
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

	/** How fihirana.org writes a verse selection: ":1-3" keeps verses 1 and 3 (a list, not a range). */
	private static String siteSelection(List<Integer> verses) {
		if (verses.isEmpty()) {
			return "";
		}
		return verses.stream().map(String::valueOf).collect(Collectors.joining("-", ":", ""));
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

	private record Lyrics(String refrain, List<VerseDTO> verses) {
	}

	/**
	 * Splits the lyrics into blocks (separated by a blank line), read in order:
	 * <ul>
	 * <li>a block opening with "Fiv :" is the refrain;</li>
	 * <li>a block with a line opening with "n. " starts verse n (lines before it, such as
	 * "Salamo 23", are dropped);</li>
	 * <li>any other block is added to the last verse, or starts verse 1 when there is none yet.</li>
	 * </ul>
	 * A song with no numbered verse at all (most fihirana fanampiny and antema) has one verse per
	 * block, numbered in order, so that each one stays a slide of its own.
	 */
	private static Lyrics parseLyrics(String lyrics) {
		List<String> blocks = BLANK_LINE.splitAsStream(lyrics.strip())
				.map(String::strip)
				.filter(block -> !block.isEmpty())
				.toList();
		boolean hasNumberedVerse = blocks.stream().anyMatch(block -> VERSE_START.matcher(block).find());
		StringBuilder refrain = new StringBuilder();
		List<VerseDTO> verses = new ArrayList<>();
		for (String block : blocks) {
			Matcher refrainMatcher = REFRAIN_START.matcher(block);
			Matcher verseMatcher = VERSE_START.matcher(block);
			if (refrainMatcher.lookingAt()) {
				appendLines(refrain, block.substring(refrainMatcher.end()).strip());
			}
			else if (verseMatcher.find()) {
				verses.add(new VerseDTO(Integer.parseInt(verseMatcher.group("number")),
						block.substring(verseMatcher.end()).strip()));
			}
			else if (!hasNumberedVerse || verses.isEmpty()) {
				verses.add(new VerseDTO(verses.size() + 1, block));
			}
			else {
				VerseDTO last = verses.removeLast();
				verses.add(new VerseDTO(last.number(), last.text() + "\n" + block));
			}
		}
		return new Lyrics(refrain.isEmpty() ? null : refrain.toString(), verses);
	}

	private static void appendLines(StringBuilder text, String lines) {
		if (!text.isEmpty()) {
			text.append('\n');
		}
		text.append(lines);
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
