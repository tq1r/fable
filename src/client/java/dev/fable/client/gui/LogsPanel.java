package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.FableLog;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

public final class LogsPanel {
	private static final int HEADER_HEIGHT = 32;
	private static final int PADDING = 12;
	private static final int LINE_HEIGHT = 14;
	private static final int LINE_GAP = 2;
	private static final int BUTTON_WIDTH = 80;
	private static final int BUTTON_HEIGHT = 18;
	private static final int COLOR_BG = -15461352;
	private static final int COLOR_HEADER = -14935004;
	private static final int COLOR_BORDER = -14013904;
	private static final int COLOR_TEXT = -2565924;
	private static final int COLOR_TEXT_MUTED = -8882048;
	private static final int COLOR_TEXT_DIM = -11513768;
	private static final int COLOR_HOVER = -14342864;
	private static final int COLOR_ACCENT = -4144948;
	private static final int COLOR_BUTTON_BG = -14935004;
	private static final int COLOR_BUTTON_HOVER = -14013904;
	private double scrollOffset = 0.0;
	private double scrollTargetOffset = 0.0;

	public void render(GuiGraphics ctx, int x, int y, int w, int h, double alpha, int mouseX, int mouseY) {
		ctx.fill(x, y, x + w, y + h, ColorUtil.withAlpha(-15461352, alpha));
		ctx.fill(x, y, x + 1, y + h, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(x + w - 1, y, x + w, y + h, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(x, y, x + w, y + 32, ColorUtil.withAlpha(-14935004, alpha));
		ctx.fill(x, y + 32, x + w, y + 32 + 1, ColorUtil.withAlpha(-14013904, alpha));
		List<FableLog.Entry> entries = FableLog.getEntries();
		String headerText = "EVENT LOG  (" + entries.size() + " entries)";
		ctx.drawString(FableClient.MC.font, headerText, x + 12, y + 12, ColorUtil.withAlpha(-4144948, alpha), false);
		int btnY = y + 7;
		int btnX = x + w - 12;
		boolean clearHover = mouseX >= (btnX -= 80) && mouseX <= btnX + 80 && mouseY >= btnY && mouseY <= btnY + 18;
		ctx.fill(btnX, btnY, btnX + 80, btnY + 18, ColorUtil.withAlpha(clearHover ? -14013904 : -14935004, alpha));
		ctx.fill(btnX, btnY, btnX + 80, btnY + 1, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX, btnY + 18 - 1, btnX + 80, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX, btnY, btnX + 1, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX + 80 - 1, btnY, btnX + 80, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		String clearText = "Clear";
		int clearTextW = FableClient.MC.font.width(clearText);
		ctx.drawString(FableClient.MC.font, clearText, btnX + (80 - clearTextW) / 2, btnY + 5, ColorUtil.withAlpha(-2565924, alpha), false);
		boolean copyRecentHover = mouseX >= (btnX -= 86) && mouseX <= btnX + 80 && mouseY >= btnY && mouseY <= btnY + 18;
		ctx.fill(btnX, btnY, btnX + 80, btnY + 18, ColorUtil.withAlpha(copyRecentHover ? -14013904 : -14935004, alpha));
		ctx.fill(btnX, btnY, btnX + 80, btnY + 1, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX, btnY + 18 - 1, btnX + 80, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX, btnY, btnX + 1, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX + 80 - 1, btnY, btnX + 80, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		String copyRecentText = "Copy 50";
		int copyRecentTextW = FableClient.MC.font.width(copyRecentText);
		ctx.drawString(FableClient.MC.font, copyRecentText, btnX + (80 - copyRecentTextW) / 2, btnY + 5, ColorUtil.withAlpha(-2565924, alpha), false);
		boolean copyAllHover = mouseX >= (btnX -= 86) && mouseX <= btnX + 80 && mouseY >= btnY && mouseY <= btnY + 18;
		ctx.fill(btnX, btnY, btnX + 80, btnY + 18, ColorUtil.withAlpha(copyAllHover ? -14013904 : -14935004, alpha));
		ctx.fill(btnX, btnY, btnX + 80, btnY + 1, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX, btnY + 18 - 1, btnX + 80, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX, btnY, btnX + 1, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		ctx.fill(btnX + 80 - 1, btnY, btnX + 80, btnY + 18, ColorUtil.withAlpha(-14013904, alpha));
		String copyAllText = "Copy All";
		int copyAllTextW = FableClient.MC.font.width(copyAllText);
		ctx.drawString(FableClient.MC.font, copyAllText, btnX + (80 - copyAllTextW) / 2, btnY + 5, ColorUtil.withAlpha(-4144948, alpha), false);
		this.scrollOffset += (this.scrollTargetOffset - this.scrollOffset) * 0.3;
		if (Math.abs(this.scrollTargetOffset - this.scrollOffset) < 0.5) {
			this.scrollOffset = this.scrollTargetOffset;
		}
		int listY = y + 32 + 12;
		int listH = h - 32 - 24;
		int lineY = listY - (int) this.scrollOffset;
		for (FableLog.Entry e : entries) {
			if (lineY + 14 < listY) {
				lineY += 16;
				continue;
			}
			if (lineY > listY + listH) break;
			String time = e.formatted().substring(1, 9);
			Object line = time + " [" + e.level.label + "] [" + e.source + "] " + e.message;
			int maxWidth = w - 24;
			if (FableClient.MC.font.width((String) line) > maxWidth) {
				while (FableClient.MC.font.width((String) line + "...") > maxWidth && ((String) line).length() > 10) {
					line = ((String) line).substring(0, ((String) line).length() - 1);
				}
				line = (String) line + "...";
			}
			int lineColor = ColorUtil.withAlpha(e.level.color, alpha);
			ctx.drawString(FableClient.MC.font, (String) line, x + 12, lineY, lineColor, false);
			lineY += 16;
		}
		if (entries.isEmpty()) {
			String emptyMsg = "No logs yet. Enable a module or trigger an event.";
			int msgW = FableClient.MC.font.width(emptyMsg);
			ctx.drawString(FableClient.MC.font, emptyMsg, x + w / 2 - msgW / 2, listY + 40, ColorUtil.withAlpha(-8882048, alpha), false);
		}
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button, int x, int y, int w, int h) {
		if (button != 0) {
			return false;
		}
		int btnY = y + 7;
		int btnX = x + w - 12;
		if (mouseX >= (double) (btnX -= 80) && mouseX <= (double) (btnX + 80) && mouseY >= (double) btnY && mouseY <= (double) (btnY + 18)) {
			FableLog.clear();
			return true;
		}
		if (mouseX >= (double) (btnX -= 86) && mouseX <= (double) (btnX + 80) && mouseY >= (double) btnY && mouseY <= (double) (btnY + 18)) {
			String log = FableLog.exportRecent(50);
			this.copyToClipboard(log);
			FableLog.success("LogsPanel", "Copied 50 recent entries to clipboard");
			return true;
		}
		if (mouseX >= (double) (btnX -= 86) && mouseX <= (double) (btnX + 80) && mouseY >= (double) btnY && mouseY <= (double) (btnY + 18)) {
			String log = FableLog.exportAll();
			this.copyToClipboard(log);
			FableLog.success("LogsPanel", "Copied " + FableLog.getEntries().size() + " entries to clipboard");
			return true;
		}
		return false;
	}

	public void mouseScrolled(double verticalAmount) {
		this.scrollTargetOffset += verticalAmount * 20.0;
		if (this.scrollTargetOffset < 0.0) {
			this.scrollTargetOffset = 0.0;
		}
	}

	private void copyToClipboard(String text) {
		try {
			GLFW.glfwSetClipboardString(FableClient.MC.getWindow().handle(), text);
		} catch (Throwable throwable) {
			FableClient.LOGGER.debug("[LogsPanel] suppressed Throwable", throwable);
		}
	}
}
