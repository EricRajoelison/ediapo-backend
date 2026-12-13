package fr.ediapo.backend.util;

import java.util.regex.Pattern;

public final class TextUtil {

	// String.strip() keeps non-breaking spaces (U+00A0), so strip every Unicode space/control character ourselves.
	private static final Pattern EDGE_SPACES = Pattern.compile("^[\\p{Z}\\s\\p{Cc}]+|[\\p{Z}\\s\\p{Cc}]+$");

	private TextUtil() {
	}

	/** Removes leading and trailing Unicode spaces and control characters. */
	public static String stripEdges(String text) {
		return EDGE_SPACES.matcher(text).replaceAll("");
	}
}
