package fr.ediapo.backend.song;

/** Fetches the raw HTML of the fihirana.org "multiple search by number" page. */
public interface FihiranaPageClient {

	/** @throws SongSourceUnavailableException when the page cannot be fetched */
	String fetchResultPage(String number);
}
