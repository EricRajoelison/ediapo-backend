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
}
