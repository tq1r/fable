package dev.fable.client.util;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Frame-rate meter feeding the ClickGUI status bar ("FPS: X"). Aspirin
 * sampled Minecraft's own FPS once a second from its tick listener; Fable
 * instead counts rendered frames (fed from the NanoVG flip hook, which
 * fires once per presented frame) and derives FPS from the recent
 * inter-frame span — same external behavior, no reflection into MC fields.
 */
public final class FpsCounter {
	private static final int SAMPLES = 90;
	private final Deque<Long> frameTimes = new ArrayDeque<>();
	private int frames;
	private int fps;

	/** Called once per presented frame (NanoHook flip). */
	public synchronized void onFrame() {
		long now = System.nanoTime();
		this.frameTimes.addLast(now);
		while (this.frameTimes.size() > SAMPLES) {
			this.frameTimes.removeFirst();
		}
		this.frames++;
	}

	/** Called per client tick (mirrors the old UpdateListener cadence). */
	public synchronized void tick() {
		this.recompute();
	}

	private void recompute() {
		if (this.frameTimes.size() < 2) {
			this.fps = 0;
			return;
		}
		long spanNs = this.frameTimes.getLast() - this.frameTimes.getFirst();
		if (spanNs <= 0) {
			this.fps = 0;
			return;
		}
		double seconds = spanNs / 1_000_000_000.0;
		this.fps = (int) Math.round((this.frameTimes.size() - 1) / seconds);
	}

	public synchronized int get() {
		this.recompute();
		return this.fps;
	}
}
