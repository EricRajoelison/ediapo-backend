package fr.ediapo.backend.client;

import fr.ediapo.backend.exception.BibleSourceUnavailableException;
import fr.ediapo.backend.model.dto.BibleVersionDTO;
import java.util.List;

/** Where Bible versions and passages come from. Single entry point so the provider can be swapped. */
public interface BibleSource {

	/**
	 * @param language "fr" or "mg"
	 * @return the versions in that language that the application is allowed to use
	 * @throws BibleSourceUnavailableException when the source cannot be reached or answers unexpectedly
	 */
	List<BibleVersionDTO> findVersions(String language);
}
