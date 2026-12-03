package fr.ediapo.backend.client;

import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
import fr.ediapo.backend.model.dto.PassageDTO;
import java.util.List;

/** Where Bible versions and passages come from. Single entry point so the provider can be swapped. */
public interface BibleSource {

	/**
	 * @param language "fr" or "mg"
	 * @return the versions in that language that the application is allowed to use
	 * @throws BibleSourceUnavailableException when the source cannot be reached or answers unexpectedly
	 */
	List<BibleVersionDTO> findVersions(String language);

	/**
	 * Reads one passage inside one chapter.
	 *
	 * @param book USFM code, already validated
	 * @param verses "16", "16-18", or null for the whole chapter, already validated
	 * @throws fr.ediapo.backend.exception.BibleVersionNotAllowedException when the version's licence is not accepted
	 * @throws fr.ediapo.backend.exception.PassageNotFoundException when the passage does not exist
	 * @throws BibleSourceUnavailableException when the source cannot be reached or answers unexpectedly
	 */
	PassageDTO findPassage(int versionId, String book, int chapter, String verses);
}
