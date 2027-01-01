/*
 * Fable Client — lifetime player statistics, tracked locally on this machine.
 *
 * Persisted to config/fable-stats.json (atomic temp-file write). Nothing
 * ever leaves the client; the Profile page reads from this singleton only.
 *
 * Tracking sources:
 *   - client tick: playtime, distance, deaths (hp <= 0 poll)
 *   - interaction hooks: blocks broken / placed, attacks
 */
package dev.fable.client.stats;

import dev.fable.client.FableClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class StatsTracker {
	public static final StatsTracker INSTANCE = new StatsTracker();
	private static final Path STATS_FILE = Path.of("config", "fable-stats.json");
	private static final long TICK_MS = 50L;
	private static final double TELEPORT_GUARD_CM = 100.0 * 100.0; // 100 blocks in one tick = teleport/respawn
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

	private long totalPlayTimeMs;
	private double totalDistanceCm;
	private long blocksBroken;
	private long blocksPlaced;
	private long attacks;
	private long deaths;
	private String firstSeen;
	private final TreeMap<String, DayStats> daily = new TreeMap<String, DayStats>();

	// ---- session (never persisted) ----
	private double sessionDistanceCm;
	private long sessionPlayTimeMs;
	private long sessionBlocks;
	private long sessionAttacks;
	private long sessionDeaths;

	private double lastX, lastY, lastZ;
	private boolean hasLast;
	private boolean wasDead;
	private int saveCountdown = 100;
	private boolean dirty;

	public static final class DayStats {
		public long ms;
		public double distanceCm;
		public long blocks;
		public long attacks;
		public long deaths;
	}

	public static final class DayPoint {
		public final String date;
		public final long ms;
		public final double distanceCm;
		public final long blocks;
		public final long attacks;
		public final long deaths;
		DayPoint(String date, DayStats s) {
			this.date = date; this.ms = s.ms; this.distanceCm = s.distanceCm;
			this.blocks = s.blocks; this.attacks = s.attacks; this.deaths = s.deaths;
		}
	}

	private StatsTracker() {
		this.load();
	}

	// -- hooks called from mixins (all no-op safe) ---------------------------

	public static void onBlockBroken() {
		INSTANCE.blocksBroken++;
		INSTANCE.sessionBlocks++;
		INSTANCE.today().blocks++;
		INSTANCE.dirty = true;
	}

	public static void onBlockPlaced() {
		INSTANCE.blocksPlaced++;
		INSTANCE.sessionBlocks++;
		INSTANCE.today().blocks++;
		INSTANCE.dirty = true;
	}

	public static void onAttack() {
		INSTANCE.attacks++;
		INSTANCE.sessionAttacks++;
		INSTANCE.today().attacks++;
		INSTANCE.dirty = true;
	}

	// -- tick ---------------------------------------------------------------

	public void onUpdate() {
		if (FableClient.MC.player == null || FableClient.MC.level == null) {
			this.hasLast = false;
			this.wasDead = false;
			return;
		}
		// Playtime — count ticks spent in a world, not in menus.
		this.totalPlayTimeMs += TICK_MS;
		this.sessionPlayTimeMs += TICK_MS;
		DayStats today = this.today();
		today.ms += TICK_MS;
		this.dirty = true;

		// Distance — guarded against teleports/respawns.
		double x = FableClient.MC.player.getX();
		double y = FableClient.MC.player.getY();
		double z = FableClient.MC.player.getZ();
		if (this.hasLast) {
			double dx = x - this.lastX, dy = y - this.lastY, dz = z - this.lastZ;
			double distCm = Math.sqrt(dx * dx + dy * dy + dz * dz) * 100.0;
			if (distCm > 1.0 && distCm < TELEPORT_GUARD_CM) {
				this.totalDistanceCm += distCm;
				this.sessionDistanceCm += distCm;
				today.distanceCm += distCm;
			}
		}
		this.lastX = x; this.lastY = y; this.lastZ = z; this.hasLast = true;

		// Deaths — hp <= 0 rising edge (same pattern as the DeathCounter HUD).
		float hp = FableClient.MC.player.getHealth();
		if (hp <= 0.0f && !this.wasDead) {
			this.deaths++;
			this.sessionDeaths++;
			today.deaths++;
			this.wasDead = true;
		} else if (hp > 0.0f && this.wasDead) {
			this.wasDead = false;
		}

		if (--this.saveCountdown <= 0) {
			this.saveCountdown = 100; // every 5s
			this.save();
		}
	}

	// -- derived stats -------------------------------------------------------

	public long getTotalPlayTimeMs() { return this.totalPlayTimeMs; }
	public double getTotalDistanceCm() { return this.totalDistanceCm; }
	public long getBlocksBroken() { return this.blocksBroken; }
	public long getBlocksPlaced() { return this.blocksPlaced; }
	public long getBlocksTotal() { return this.blocksBroken + this.blocksPlaced; }
	public long getAttacks() { return this.attacks; }
	public long getDeaths() { return this.deaths; }
	public String getFirstSeen() { return this.firstSeen == null ? LocalDate.now().format(DATE) : this.firstSeen; }

	public long getSessionPlayTimeMs() { return this.sessionPlayTimeMs; }
	public double getSessionDistanceCm() { return this.sessionDistanceCm; }
	public long getSessionBlocks() { return this.sessionBlocks; }
	public long getSessionAttacks() { return this.sessionAttacks; }

	public double getTotalHours() { return this.totalPlayTimeMs / 3600000.0; }

	/** One "level" per 10 hours played, starting at level 1. */
	public int getLevel() { return (int) (this.getTotalHours() / 10.0) + 1; }

	/** 0..1 progress toward the next level. */
	public double getLevelProgress() {
		double mod = this.getTotalHours() % 10.0;
		return mod / 10.0;
	}

	public long getMillisToNextLevel() {
		double remainingHours = 10.0 - (this.getTotalHours() % 10.0);
		return (long) (remainingHours * 3600000.0);
	}

	/** Consecutive days with any playtime, counting back from today (or yesterday). */
	public int getCurrentStreak() {
		int streak = 0;
		LocalDate day = LocalDate.now();
		DayStats today = this.daily.get(day.format(DATE));
		// If today hasn't been played yet, the streak lives on yesterday's run.
		if (today == null || today.ms <= 0) {
			day = day.minusDays(1);
		}
		while (true) {
			DayStats s = this.daily.get(day.format(DATE));
			if (s == null || s.ms <= 0) break;
			streak++;
			day = day.minusDays(1);
		}
		return streak;
	}

	/** Longest run of consecutive played days in the whole history. */
	public int getBestStreak() {
		int best = 0, run = 0;
		LocalDate prev = null;
		for (Map.Entry<String, DayStats> e : this.daily.entrySet()) {
			if (e.getValue().ms <= 0) { run = 0; prev = null; continue; }
			LocalDate d = LocalDate.parse(e.getKey(), DATE);
			if (prev != null && prev.plusDays(1).equals(d)) {
				run++;
			} else {
				run = 1;
			}
			if (run > best) best = run;
			prev = d;
		}
		return best;
	}

	public int getDaysPlayed() {
		int n = 0;
		for (DayStats s : this.daily.values()) {
			if (s.ms > 0) n++;
		}
		return n;
	}

	/** The last n days (oldest first, today last) including zero-fill for gaps. */
	public List<DayPoint> lastDays(int n) {
		List<DayPoint> out = new ArrayList<DayPoint>(n);
		LocalDate today = LocalDate.now();
		for (int i = n - 1; i >= 0; --i) {
			LocalDate d = today.minusDays(i);
			DayStats s = this.daily.get(d.format(DATE));
			out.add(new DayPoint(d.format(DATE), s == null ? new DayStats() : s));
		}
		return out;
	}

	/** Sum of the last 7 days (inclusive of today). */
	public DayStats weekTotals() { return this.sumDays(7); }
	public DayStats monthTotals() { return this.sumDays(30); }

	private DayStats sumDays(int n) {
		DayStats out = new DayStats();
		for (DayPoint p : this.lastDays(n)) {
			out.ms += p.ms;
			out.distanceCm += p.distanceCm;
			out.blocks += p.blocks;
			out.attacks += p.attacks;
			out.deaths += p.deaths;
		}
		return out;
	}

	/** Strongest lifetime stat — used to derive the player's title. */
	public String playstyleTitle() {
		long[] axes = { this.getAttacks(), this.blocksBroken, this.blocksPlaced, (long) (this.getTotalHours() * 100.0), (long) (this.totalDistanceCm / 1000.0) };
		String[] names = { "The Fighter", "The Miner", "The Builder", "The Veteran", "The Explorer" };
		long best = 0;
		int bestIdx = -1;
		for (int i = 0; i < axes.length; i++) {
			if (axes[i] > best) { best = axes[i]; bestIdx = i; }
		}
		if (bestIdx < 0) return "The New Recruit";
		return names[bestIdx];
	}

	/** Normalized 0..1 radar axes: Fighter, Miner, Builder, Explorer, Veteran. */
	public double[] playstyleAxes() {
		double fighter = this.attacks;
		double miner = this.blocksBroken;
		double builder = this.blocksPlaced;
		double explorer = this.totalDistanceCm / 1000.0; // km
		double veteran = this.getTotalHours() * 40.0;    // 10h = 400, comparable to hundreds of blocks/attacks
		double max = Math.max(1.0, Math.max(fighter, Math.max(miner, Math.max(builder, Math.max(explorer, veteran)))));
		return new double[] { fighter / max, miner / max, builder / max, explorer / max, veteran / max };
	}

	// -- persistence ---------------------------------------------------------

	private DayStats today() {
		String key = LocalDate.now().format(DATE);
		return this.daily.computeIfAbsent(key, k -> new DayStats());
	}

	public synchronized void save() {
		if (!this.dirty) {
			return;
		}
		try {
			Path dir = STATS_FILE.getParent();
			if (dir != null && Files.notExists(dir, new LinkOption[0])) {
				Files.createDirectories(dir);
			}
			JsonObject root = new JsonObject();
			root.addProperty("version", 1);
			root.addProperty("totalPlayTimeMs", this.totalPlayTimeMs);
			root.addProperty("totalDistanceCm", this.totalDistanceCm);
			root.addProperty("blocksBroken", this.blocksBroken);
			root.addProperty("blocksPlaced", this.blocksPlaced);
			root.addProperty("attacks", this.attacks);
			root.addProperty("deaths", this.deaths);
			root.addProperty("firstSeen", this.getFirstSeen());
			JsonObject dj = new JsonObject();
			for (Map.Entry<String, DayStats> e : this.daily.entrySet()) {
				JsonObject d = new JsonObject();
				DayStats s = e.getValue();
				d.addProperty("ms", s.ms);
				d.addProperty("distanceCm", s.distanceCm);
				d.addProperty("blocks", s.blocks);
				d.addProperty("attacks", s.attacks);
				d.addProperty("deaths", s.deaths);
				dj.add(e.getKey(), d);
			}
			root.add("daily", dj);
			Path tmp = STATS_FILE.resolveSibling(STATS_FILE.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
			try {
				Files.move(tmp, STATS_FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (java.nio.file.AtomicMoveNotSupportedException e) {
				Files.move(tmp, STATS_FILE, StandardCopyOption.REPLACE_EXISTING);
			}
			this.dirty = false;
		} catch (IOException e) {
			FableClient.LOGGER.error("[Stats] Failed to save stats", e);
		}
	}

	private void load() {
		try {
			if (Files.notExists(STATS_FILE, new LinkOption[0])) {
				this.firstSeen = LocalDate.now().format(DATE);
				return;
			}
			JsonObject root = JsonParser.parseString(Files.readString(STATS_FILE, StandardCharsets.UTF_8)).getAsJsonObject();
			this.totalPlayTimeMs = root.has("totalPlayTimeMs") ? root.get("totalPlayTimeMs").getAsLong() : 0L;
			this.totalDistanceCm = root.has("totalDistanceCm") ? root.get("totalDistanceCm").getAsDouble() : 0.0;
			this.blocksBroken = root.has("blocksBroken") ? root.get("blocksBroken").getAsLong() : 0L;
			this.blocksPlaced = root.has("blocksPlaced") ? root.get("blocksPlaced").getAsLong() : 0L;
			this.attacks = root.has("attacks") ? root.get("attacks").getAsLong() : 0L;
			this.deaths = root.has("deaths") ? root.get("deaths").getAsLong() : 0L;
			this.firstSeen = root.has("firstSeen") ? root.get("firstSeen").getAsString() : LocalDate.now().format(DATE);
			if (root.has("daily")) {
				for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("daily").entrySet()) {
					try {
						LocalDate.parse(e.getKey(), DATE); // validate key
						JsonObject d = e.getValue().getAsJsonObject();
						DayStats s = new DayStats();
						s.ms = d.has("ms") ? d.get("ms").getAsLong() : 0L;
						s.distanceCm = d.has("distanceCm") ? d.get("distanceCm").getAsDouble() : 0.0;
						s.blocks = d.has("blocks") ? d.get("blocks").getAsLong() : 0L;
						s.attacks = d.has("attacks") ? d.get("attacks").getAsLong() : 0L;
						s.deaths = d.has("deaths") ? d.get("deaths").getAsLong() : 0L;
						this.daily.put(e.getKey(), s);
					} catch (Exception badDay) {
						FableClient.LOGGER.warn("[Stats] Dropping bad daily entry '{}'", e.getKey());
					}
				}
			}
		} catch (Exception e) {
			FableClient.LOGGER.error("[Stats] Failed to load stats — starting fresh", e);
			this.firstSeen = LocalDate.now().format(DATE);
		}
	}
}
