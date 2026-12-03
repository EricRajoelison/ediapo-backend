package fr.ediapo.backend.client.youversion;

import fr.ediapo.backend.exception.BibleSourceUnavailableException;

/** Raw HTTP access to the YouVersion API. Returns the JSON body as is. */
public interface YouVersionApiClient {

	/**
	 * Lists Bibles for one language range.
	 *
	 * @param pageToken the {@code next_page_token} of the previous page, or null for the first page
	 * @throws BibleSourceUnavailableException on timeout, missing key, non-200 answer
	 */
	String fetchBibles(String languageRange, String pageToken);

	/**
	 * Reads the description of one Bible (name, copyright…).
	 *
	 * @throws BibleSourceUnavailableException on timeout, missing key, non-200 answer
	 */
	String fetchBible(int bibleId);

	/**
	 * Reads one passage as HTML, which carries the verse markers.
	 *
	 * @param passage e.g. {@code JHN.3.16-18}, built from validated values
	 * @throws fr.ediapo.backend.exception.PassageNotFoundException when YouVersion answers 404
	 * @throws BibleSourceUnavailableException on timeout, missing key, any other non-200 answer
	 */
	String fetchPassage(int bibleId, String passage);
}
