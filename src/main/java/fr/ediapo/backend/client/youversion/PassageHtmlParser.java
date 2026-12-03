package fr.ediapo.backend.client.youversion;

import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.model.dto.PassageVerseDTO;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

/**
 * Cuts the HTML of a YouVersion passage into verses. A verse starts at an empty {@code <span class="yv-v" v="N">}
 * marker and lasts until the next marker, even across paragraphs. Each block ({@code <div>}) after the first text of a
 * verse starts a new line, which keeps the lines of a poem.
 */
final class PassageHtmlParser {

	private PassageHtmlParser() {
	}

	static List<PassageVerseDTO> parse(String html, int chapter) {
		List<Integer> numbers = new ArrayList<>();
		List<StringBuilder> texts = new ArrayList<>();
		walk(Jsoup.parseBodyFragment(html).body(), numbers, texts);
		List<PassageVerseDTO> verses = new ArrayList<>();
		for (int i = 0; i < numbers.size(); i++) {
			verses.add(new PassageVerseDTO(chapter, numbers.get(i), clean(texts.get(i))));
		}
		if (verses.isEmpty() || verses.stream().anyMatch(v -> v.text().isEmpty())) {
			throw new BibleSourceUnavailableException("YouVersion passage has no verse marker or an empty verse");
		}
		return List.copyOf(verses);
	}

	private static void walk(Node node, List<Integer> numbers, List<StringBuilder> texts) {
		for (Node child : node.childNodes()) {
			if (child instanceof TextNode text) {
				// Text before the first marker (a heading, say) belongs to no verse.
				if (!texts.isEmpty()) {
					texts.get(texts.size() - 1).append(text.getWholeText());
				}
			}
			else if (child instanceof Element element) {
				if (element.hasClass("yv-v")) {
					startVerse(element.attr("v"), numbers, texts);
				}
				else if (element.hasClass("yv-vlbl")) {
					// The printed verse number: not part of the text.
				}
				else {
					boolean block = element.tagName().equals("div") && !texts.isEmpty();
					if (block) {
						texts.get(texts.size() - 1).append('\n');
					}
					walk(element, numbers, texts);
				}
			}
		}
	}

	private static void startVerse(String marker, List<Integer> numbers, List<StringBuilder> texts) {
		int number;
		try {
			number = Integer.parseInt(marker);
		}
		catch (NumberFormatException e) {
			throw new BibleSourceUnavailableException("YouVersion verse marker is not a number: " + marker);
		}
		// The same marker again (a verse split over two paragraphs) continues the verse.
		if (!numbers.isEmpty() && numbers.get(numbers.size() - 1) == number) {
			return;
		}
		numbers.add(number);
		texts.add(new StringBuilder());
	}

	/** Collapses spaces, keeps single newlines between lines, drops blank lines and non-breaking spaces. */
	private static String clean(StringBuilder raw) {
		List<String> lines = new ArrayList<>();
		for (String line : raw.toString().replace(' ', ' ').split("\n")) {
			String collapsed = line.replaceAll("\\s+", " ").strip();
			if (!collapsed.isEmpty()) {
				lines.add(collapsed);
			}
		}
		return String.join("\n", lines);
	}
}
