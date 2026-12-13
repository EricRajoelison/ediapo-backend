package fr.ediapo.backend.model.dto;

import java.util.Arrays;
import java.util.Optional;

/** The closed list of étape types. {@code available} is false for types delivered by later tickets. */
public enum EtapeType {
	CHANT("chant", false),
	LECTURE_BIBLIQUE("lecture-biblique", false),
	DECLARATION_FOI("declaration-foi", true),
	PRIERE("priere", true),
	IMAGE("image", false),
	NOUVELLES("nouvelles", true),
	SLIDE_LIBRE("slide-libre", true);

	private final String code;
	private final boolean available;

	EtapeType(String code, boolean available) {
		this.code = code;
		this.available = available;
	}

	public String code() {
		return code;
	}

	public boolean isAvailable() {
		return available;
	}

	public static Optional<EtapeType> fromCode(String code) {
		return Arrays.stream(values()).filter(type -> type.code.equals(code)).findFirst();
	}
}
