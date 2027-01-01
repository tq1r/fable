package dev.fable.client.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Display-only name sanitization: replaces the local player's username with
 * "You" everywhere Fable renders text (toasts, etc.). Ported from the old
 * Aspirin client.
 */
public final class NameSanitizer {
	private static volatile String ownName = "";
	private static volatile boolean protectOwn = true;
	private static volatile boolean hideOthers = false;

	private NameSanitizer() {
	}

	public static void setOwnName(String name) {
		ownName = name == null ? "" : name;
	}

	public static void setProtectOwn(boolean v) {
		protectOwn = v;
	}

	public static void setHideOthers(boolean v) {
		hideOthers = v;
	}

	public static String getOwnName() {
		return ownName;
	}

	public static boolean isProtectOwn() {
		return protectOwn;
	}

	public static boolean isHideOthers() {
		return hideOthers;
	}

	public static String sanitize(String text) {
		if (text == null || text.isEmpty()) {
			return text;
		}
		if (protectOwn && !ownName.isEmpty()) {
			text = text.replace(ownName, "You");
		}
		return text;
	}

	public static Component sanitizeText(Component text) {
		if (text == null) {
			return null;
		}
		String original = text.getString();
		String sanitized = sanitize(original);
		if (sanitized.equals(original)) {
			return text;
		}
		MutableComponent copy = Component.literal(sanitized).setStyle(text.getStyle());
		return copy;
	}

	public static boolean shouldHideOther(String name) {
		if (!hideOthers || name == null || name.isEmpty()) {
			return false;
		}
		return !name.equals(ownName);
	}

	public static String sanitizePlayerName(String name) {
		if (name == null || name.isEmpty()) {
			return name;
		}
		if (protectOwn && name.equals(ownName)) {
			return "You";
		}
		if (hideOthers && !name.equals(ownName)) {
			return "***";
		}
		return name;
	}
}
