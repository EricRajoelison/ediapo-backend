package fr.ediapo.backend.util;

/** Picks the readable text color (white or black) for a theme color. */
public final class TextColorUtil {

	public static final String WHITE = "#FFFFFF";
	public static final String BLACK = "#000000";

	// Luminance at which white and black text have the same WCAG contrast ratio.
	private static final double EQUAL_CONTRAST_LUMINANCE = 0.179;

	private TextColorUtil() {
	}

	/** @param themeColor {@code #RRGGBB} */
	public static String textColorFor(String themeColor) {
		double red = linear(Integer.parseInt(themeColor.substring(1, 3), 16));
		double green = linear(Integer.parseInt(themeColor.substring(3, 5), 16));
		double blue = linear(Integer.parseInt(themeColor.substring(5, 7), 16));
		double luminance = 0.2126 * red + 0.7152 * green + 0.0722 * blue;
		return luminance > EQUAL_CONTRAST_LUMINANCE ? BLACK : WHITE;
	}

	private static double linear(int channel) {
		double value = channel / 255.0;
		return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
	}
}
