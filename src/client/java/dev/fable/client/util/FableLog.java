package dev.fable.client.util;

import dev.fable.client.FableClient;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

public final class FableLog {
	private static final ConcurrentLinkedDeque<Entry> entries = new ConcurrentLinkedDeque();
	private static final int MAX_ENTRIES = 500;

	private FableLog() {
	}

	public static void log(Level level, String source, String message) {
		Entry e = new Entry(System.currentTimeMillis(), level, source, message);
		entries.addFirst(e);
		while (entries.size() > 500) {
			entries.removeLast();
		}
		String formatted = e.formatted();
		switch (level.ordinal()) {
			case 2: {
				FableClient.LOGGER.error(formatted);
				break;
			}
			case 1: {
				FableClient.LOGGER.warn(formatted);
				break;
			}
			default: {
				FableClient.LOGGER.info(formatted);
			}
		}
	}

	public static void info(String source, String message) {
		FableLog.log(Level.INFO, source, message);
	}

	public static void warn(String source, String message) {
		FableLog.log(Level.WARN, source, message);
	}

	public static void error(String source, String message) {
		FableLog.log(Level.ERROR, source, message);
	}

	public static void success(String source, String message) {
		FableLog.log(Level.SUCCESS, source, message);
	}

	public static void security(String source, String message) {
		FableLog.log(Level.SECURITY, source, message);
	}

	public static void tracker(String source, String message) {
		FableLog.log(Level.TRACKER, source, message);
	}

	public static List<Entry> getEntries() {
		return new ArrayList<Entry>(entries);
	}

	public static List<Entry> getEntriesByLevel(Level level) {
		ArrayList<Entry> filtered = new ArrayList<Entry>();
		for (Entry e : entries) {
			if (e.level != level) continue;
			filtered.add(e);
		}
		return filtered;
	}

	public static void clear() {
		entries.clear();
		FableLog.info("FableLog", "Log cleared by user");
	}

	public static String exportAll() {
		ArrayList<Entry> snapshot = new ArrayList<Entry>(entries);
		Collections.reverse(snapshot);
		StringBuilder sb = new StringBuilder();
		sb.append("=== Fable Client Log Export ===\n");
		sb.append("Exported: ").append(new Date()).append("\n");
		sb.append("Version: ").append(FableClient.VERSION).append("\n");
		sb.append("Entries: ").append(snapshot.size()).append("\n\n");
		for (Entry e : snapshot) {
			sb.append(e.formatted()).append("\n");
		}
		return sb.toString();
	}

	public static String exportRecent(int count) {
		List<Entry> snapshot = new ArrayList<Entry>(entries);
		if (snapshot.size() > count) {
			snapshot = snapshot.subList(0, count);
		}
		Collections.reverse(snapshot);
		StringBuilder sb = new StringBuilder();
		sb.append("=== Fable Client Log (last ").append(snapshot.size()).append(" entries) ===\n\n");
		for (Entry e : snapshot) {
			sb.append(e.formatted()).append("\n");
		}
		return sb.toString();
	}

	public static class Entry {
		public final long timestamp;
		public final Level level;
		public final String source;
		public final String message;

		public Entry(long timestamp, Level level, String source, String message) {
			this.timestamp = timestamp;
			this.level = level;
			this.source = source;
			this.message = message;
		}

		public String formatted() {
			String time = LocalDateTime.ofInstant(Instant.ofEpochMilli(this.timestamp), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
			return "[" + time + "] [" + this.level.label + "] [" + this.source + "] " + this.message;
		}
	}

	public static enum Level {
		INFO("INFO", -5723984),
		WARN("WARN", -3561392),
		ERROR("ERROR", -38037),
		SUCCESS("OK", -11870592),
		SECURITY("SEC", -38037),
		TRACKER("TRACK", -14494738);

		public final String label;
		public final int color;

		private Level(String label, int color) {
			this.label = label;
			this.color = color;
		}
	}
}
