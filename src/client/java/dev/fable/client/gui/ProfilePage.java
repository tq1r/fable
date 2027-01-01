/*
 * Fable Client — Profile page (ClickGUI page 3), modelled on the reference
 * "stellar profile" UI the owner pointed at, but with original Fable art
 * and only locally-tracked lifetime stats (nothing fabricated, nothing
 * uploaded).
 *
 * Layout: identity card (left) · stat cards + activity chart (center) ·
 * session + playstyle radar (right). All drawing is procedural.
 */
package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.license.LicenseManager;
import dev.fable.client.stats.StatsTracker;
import dev.fable.client.util.ColorUtil;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class ProfilePage {
    private int rangeDays = 7;

    // ------------------------------------------------------------- render

    public void render(GuiGraphics ctx, int sw, int sh, double alpha, int mouseX, int mouseY) {
        StatsTracker stats = FableClient.STATS;
        if (stats == null) {
            return;
        }
        int contentTop = 46;
        int bottomPad = 20;
        double a = alpha;
        int fullH = sh - contentTop - bottomPad;
        int leftW = Math.min(226, (int) (sw * 0.27));
        int rightW = Math.min(198, (int) (sw * 0.235));
        int gap = 12;
        int centerX = 16 + leftW + gap;
        int rightX = sw - 16 - rightW;
        int centerW = rightX - gap - centerX;

        this.renderIdentityCard(ctx, 16, contentTop, leftW, fullH, a, stats);
        this.renderCenterColumn(ctx, centerX, contentTop, centerW, fullH, a, stats);
        this.renderRightColumn(ctx, rightX, contentTop, rightW, fullH, a, stats, mouseX, mouseY);
    }

    /** Called when the ClickGUI screen opens — reset transient view state. */
    public void resetView() {
    }

    // -- identity card ---------------------------------------------------------

    private void renderIdentityCard(GuiGraphics ctx, int x, int y, int w, int h, double alpha, StatsTracker stats) {
        ClickGui.fillRoundedRect(ctx, x, y, w, h, 14, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.92));
        ClickGui.strokeRoundedRect(ctx, x, y, w, h, 14, ColorUtil.withAlpha(ClickGui.LINE, alpha));

        // Top row: "FABLE ID" + license pill.
        ctx.drawString(FableClient.MC.font, "FABLE ID", x + 12, y + 10,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
        String license = licenseText();
        int lw = FableClient.MC.font.width(license) + 10;
        int lx = x + w - lw - 10;
        ClickGui.fillRoundedRect(ctx, lx, y + 8, lw, 12, 6, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.14));
        ctx.drawString(FableClient.MC.font, license, lx + 5, y + 10,
                ColorUtil.withAlpha(ClickGui.CREAM, alpha), false);

        // Emblem avatar.
        int cx = x + w / 2;
        int cy = y + 64;
        int r = 34;
        // Soft glow halo behind the emblem.
        UiKit.drawEmblem(ctx, cx, cy, r + 5, ClickGui.CREAM, alpha * 0.15);
        UiKit.drawEmblem(ctx, cx, cy, r, ClickGui.CREAM, alpha);

        // Player name.
        String name = playerName();
        drawScaled(ctx, name, cx, cy + r + 8, 1.5f, ColorUtil.withAlpha(ClickGui.TEXT, alpha), true);

        // Playstyle title.
        String title = stats.playstyleTitle();
        int tw = FableClient.MC.font.width(title);
        ctx.drawString(FableClient.MC.font, title, cx - tw / 2, cy + r + 26,
                ColorUtil.withAlpha(ClickGui.CREAM, alpha), false);

        // Level bar.
        int barY = cy + r + 44;
        ctx.drawString(FableClient.MC.font, "LEVEL " + stats.getLevel(), x + 12, barY,
                ColorUtil.withAlpha(ClickGui.MUTED, alpha), false);
        String toNext = UiKit.fmtDurationShort(stats.getMillisToNextLevel()) + " to level " + (stats.getLevel() + 1);
        int tnw = FableClient.MC.font.width(toNext);
        ctx.drawString(FableClient.MC.font, toNext, x + w - tnw - 12, barY,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
        int trackY = barY + 11;
        ClickGui.fillRoundedRect(ctx, x + 12, trackY, w - 24, 5, 2, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        int fillW = Math.max(4, (int) ((w - 24) * stats.getLevelProgress()));
        ClickGui.fillRoundedRect(ctx, x + 12, trackY, fillW, 5, 2, ColorUtil.withAlpha(ClickGui.CREAM, alpha));

        // Divider.
        int dy = trackY + 18;
        ctx.fill(x + 12, dy, x + w - 12, dy + 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.7));

        // Mini stats: DAYS / STREAK / SINCE.
        int my = dy + 8;
        int colW = (w - 24) / 3;
        String[][] cells = {
                { String.valueOf(stats.getDaysPlayed()), "DAYS" },
                { stats.getBestStreak() + "d", "STREAK" },
                { shortSince(stats.getFirstSeen()), "SINCE" },
        };
        for (int i = 0; i < cells.length; i++) {
            int cellX = x + 12 + i * colW;
            int vw = FableClient.MC.font.width(cells[i][0]);
            ctx.drawString(FableClient.MC.font, cells[i][0], cellX + (colW - vw) / 2, my,
                    ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
            int lw2 = FableClient.MC.font.width(cells[i][1]);
            ctx.drawString(FableClient.MC.font, cells[i][1], cellX + (colW - lw2) / 2, my + 12,
                    ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
        }
    }

    // -- center column ----------------------------------------------------------

    private void renderCenterColumn(GuiGraphics ctx, int x, int y, int w, int h, double alpha, StatsTracker stats) {
        int statH = 62;
        int gap = 8;
        int cardW = (w - 3 * gap) / 4;
        StatsTracker.DayStats week = stats.weekTotals();

        // Stat cards: PLAYTIME / DISTANCE / BLOCKS / COMBAT.
        String[][] cards = {
                { "PLAYTIME", UiKit.fmtDurationShort(stats.getTotalPlayTimeMs()), UiKit.fmtDurationShort(week.ms) + " this week" },
                { "DISTANCE", UiKit.fmtDistance(stats.getTotalDistanceCm()), UiKit.fmtDistance(week.distanceCm) + " this week" },
                { "BLOCKS", UiKit.fmtInt(stats.getBlocksTotal()), UiKit.fmtInt(week.blocks) + " this week" },
                { "COMBAT", UiKit.fmtInt(stats.getAttacks()), stats.getDeaths() + " deaths lifetime" },
        };
        for (int i = 0; i < cards.length; i++) {
            int cx = x + i * (cardW + gap);
            this.renderStatCard(ctx, cx, y, cardW, statH, alpha, cards[i][0], cards[i][1], cards[i][2]);
        }

        // Activity panel.
        int ay = y + statH + 10;
        int ah = h - statH - 10;
        ClickGui.fillRoundedRect(ctx, x, ay, w, ah, 14, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.92));
        ClickGui.strokeRoundedRect(ctx, x, ay, w, ah, 14, ColorUtil.withAlpha(ClickGui.LINE, alpha));

        ctx.drawString(FableClient.MC.font, "Activity", x + 12, ay + 9,
                ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        List<StatsTracker.DayPoint> series = stats.lastDays(this.rangeDays);
        long sum = 0;
        for (StatsTracker.DayPoint p : series) sum += p.ms;
        String sub = UiKit.fmtDurationShort(sum) + " in " + this.rangeDays + " days · avg "
                + UiKit.fmtDurationShort(sum / Math.max(1, this.rangeDays)) + " a day";
        ctx.drawString(FableClient.MC.font, sub, x + 12, ay + 21,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);

        // Segmented control 7D | 30D | 90D.
        int segH = 12;
        int segW = 26;
        int segX = x + w - 12 - 3 * (segW + 2) + 2;
        int segY = ay + 9;
        int idx = 0;
        String[] segs = { "7D", "30D", "90D" };
        int[] segIds = { 7, 30, 90 };
        for (String s : segs) {
            int sx = segX + idx * (segW + 2);
            boolean active = this.rangeDays == segIds[idx];
            ClickGui.fillRoundedRect(ctx, sx, segY, segW, segH, 6,
                    ColorUtil.withAlpha(active ? ClickGui.CREAM : ClickGui.PANEL_2, active ? alpha : alpha * 0.9));
            int tw = FableClient.MC.font.width(s);
            ctx.drawString(FableClient.MC.font, s, sx + (segW - tw) / 2, segY + 2,
                    ColorUtil.withAlpha(active ? ClickGui.BG : ClickGui.MUTED, alpha), false);
            idx++;
        }
        // Remember hit zones for clicks.
        this.segRect = new int[] { segX, segY, segW, segH, 7, 30, 90 };

        // Chart.
        int chartX = x + 12;
        int chartY = ay + 40;
        int chartW = w - 24;
        int chartH = ah - 52;
        if (chartH < 30) {
            return;
        }
        long maxMs = 1;
        for (StatsTracker.DayPoint p : series) maxMs = Math.max(maxMs, p.ms);
        // Nice-rounded max (round up to the next "nice" 10-minute block).
        long niceMax = ((maxMs / 600000L) + 1) * 600000L;
        if (niceMax < 600000L) niceMax = 600000L;

        // Gridlines + y labels (0 / avg / max).
        double avg = (double) sum / series.size();
        for (int g = 0; g <= 2; g++) {
            int gy = chartY + (int) (chartH * (g / 2.0));
            ctx.fill(chartX, gy, chartX + chartW, gy + 1, ColorUtil.withAlpha(ClickGui.LINE, alpha * (g == 2 ? 0.9 : 0.35)));
        }
        // Bars.
        int n = series.size();
        double slot = (double) chartW / n;
        double barW = Math.max(2.0, Math.min(18.0, slot * 0.58));
        for (int i = 0; i < n; i++) {
            StatsTracker.DayPoint p = series.get(i);
            double frac = (double) p.ms / (double) niceMax;
            int bh = (int) Math.round(frac * (chartH - 6));
            if (p.ms > 0 && bh < 2) bh = 2;
            int bx = (int) Math.round(chartX + i * slot + (slot - barW) / 2.0);
            int by = chartY + chartH - bh;
            boolean isToday = i == n - 1;
            // today = full accent, other days = 55% accent blended over panel
            int c = isToday ? ClickGui.CREAM : UiKit.lerpColor(ClickGui.PANEL, ClickGui.CREAM, 0.55);
            ClickGui.fillRoundedRect(ctx, bx, by, (int) barW, bh, 2, ColorUtil.withAlpha(c, alpha));
        }
        // Dashed average line.
        int avgY = chartY + chartH - (int) ((avg / niceMax) * (chartH - 6));
        this.dashLine(ctx, chartX, avgY, chartX + chartW, avgY, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.5));

        // X axis labels.
        int labelY = chartY + chartH + 3;
        if (this.rangeDays == 7) {
            for (int i = 0; i < n; i++) {
                LocalDate d = LocalDate.parse(series.get(i).date);
                String wd = d.format(DateTimeFormatter.ofPattern("EEEEE")); // narrow weekday (M T W...)
                int twd = FableClient.MC.font.width(wd);
                int lx = (int) Math.round(chartX + i * slot + (slot - twd) / 2.0);
                boolean isToday = i == n - 1;
                ctx.drawString(FableClient.MC.font, wd, lx, labelY,
                        ColorUtil.withAlpha(isToday ? ClickGui.CREAM : ClickGui.DIM, alpha), false);
            }
        } else if (this.rangeDays == 30) {
            for (int i = 0; i < n; i += 6) {
                LocalDate d = LocalDate.parse(series.get(i).date);
                String dl = String.valueOf(d.getDayOfMonth());
                int lx = (int) Math.round(chartX + i * slot);
                ctx.drawString(FableClient.MC.font, dl, lx, labelY,
                        ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
            }
        } else {
            for (int i = 0; i < n; i += 13) {
                LocalDate d = LocalDate.parse(series.get(i).date);
                String dl = d.format(DateTimeFormatter.ofPattern("MMM"));
                int lx = (int) Math.round(chartX + i * slot);
                ctx.drawString(FableClient.MC.font, dl, lx, labelY,
                        ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
            }
        }
    }

    private void renderStatCard(GuiGraphics ctx, int x, int y, int w, int h, double alpha,
                                String label, String value, String sub) {
        ClickGui.fillRoundedRect(ctx, x, y, w, h, 12, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.92));
        ClickGui.strokeRoundedRect(ctx, x, y, w, h, 12, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        // Icon dot.
        ctx.fill(x + 10, y + 11, x + 13, y + 14, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.85));
        ctx.drawString(FableClient.MC.font, label, x + 17, y + 9,
                ColorUtil.withAlpha(ClickGui.MUTED, alpha), false);
        int vw = (int) (FableClient.MC.font.width(value) * 1.32f);
        drawScaled(ctx, value, x + 10 + vw / 2, y + 21, 1.32f, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        ctx.drawString(FableClient.MC.font, sub, x + 10, y + h - 11,
                ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
    }

    // -- right column ------------------------------------------------------------

    private void renderRightColumn(GuiGraphics ctx, int x, int y, int w, int h, double alpha, StatsTracker stats, int mouseX, int mouseY) {
        // Session card.
        int sessionH = 108;
        ClickGui.fillRoundedRect(ctx, x, y, w, sessionH, 14, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.92));
        ClickGui.strokeRoundedRect(ctx, x, y, w, sessionH, 14, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        ctx.drawString(FableClient.MC.font, "This session", x + 12, y + 9,
                ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        String[] labels = { "Time", "Distance", "Blocks", "Attacks" };
        String[] values = {
                UiKit.fmtDurationShort(stats.getSessionPlayTimeMs()),
                UiKit.fmtDistance(stats.getSessionDistanceCm()),
                String.valueOf(stats.getSessionBlocks()),
                String.valueOf(stats.getSessionAttacks()),
        };
        int ry = y + 24;
        for (int i = 0; i < labels.length; i++) {
            ctx.drawString(FableClient.MC.font, labels[i], x + 12, ry,
                    ColorUtil.withAlpha(ClickGui.DIM, alpha), false);
            int vw = FableClient.MC.font.width(values[i]);
            ctx.drawString(FableClient.MC.font, values[i], x + w - 12 - vw, ry,
                    ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
            if (i < labels.length - 1) {
                ctx.fill(x + 12, ry + 10, x + w - 12, ry + 11, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.35));
            }
            ry += 19;
        }

        // Playstyle radar card.
        int radarY = y + sessionH + 10;
        int radarH = h - sessionH - 10;
        ClickGui.fillRoundedRect(ctx, x, radarY, w, radarH, 14, ColorUtil.withAlpha(ClickGui.PANEL, alpha * 0.92));
        ClickGui.strokeRoundedRect(ctx, x, radarY, w, radarH, 14, ColorUtil.withAlpha(ClickGui.LINE, alpha));
        ctx.drawString(FableClient.MC.font, "Playstyle", x + 12, radarY + 9,
                ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
        String title = stats.playstyleTitle();
        ctx.drawString(FableClient.MC.font, "[" + title + "]", x + w - 12 - (int) (FableClient.MC.font.width("[" + title + "]")), radarY + 9,
                ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.9), false);
        this.renderRadar(ctx, x, radarY + 22, w, radarH - 32, alpha, stats.playstyleAxes());
    }

    private void renderRadar(GuiGraphics ctx, int x, int y, int w, int h, double alpha, double[] v) {
        String[] labels = { "FIGHTER", "MINER", "BUILDER", "EXPLORER", "VETERAN" };
        int cx = x + w / 2;
        int cy = y + h / 2 - 2;
        int R = Math.max(18, Math.min(w, h) / 2 - 16);
        double[] px = new double[5], py = new double[5];
        for (int i = 0; i < 5; i++) {
            double ang = -Math.PI / 2.0 + i * (Math.PI * 2.0 / 5.0);
            px[i] = cx + Math.cos(ang) * R;
            py[i] = cy + Math.sin(ang) * R;
        }
        // Grid rings.
        for (double frac : new double[] { 0.33, 0.66, 1.0 }) {
            double[] gx = new double[5], gy = new double[5];
            for (int i = 0; i < 5; i++) {
                gx[i] = cx + (px[i] - cx) * frac;
                gy[i] = cy + (py[i] - cy) * frac;
            }
            UiKit.strokePolygon(ctx, gx, gy, ColorUtil.withAlpha(ClickGui.LINE, alpha * (frac == 1.0 ? 0.9 : 0.45)));
        }
        // Axis spokes.
        for (int i = 0; i < 5; i++) {
            UiKit.line(ctx, cx, cy, (int) px[i], (int) py[i], ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.4));
        }
        // Value polygon.
        double[] vx = new double[5], vy = new double[5];
        for (int i = 0; i < 5; i++) {
            double frac = Math.max(0.06, v[i]);
            vx[i] = cx + (px[i] - cx) * frac;
            vy[i] = cy + (py[i] - cy) * frac;
        }
        UiKit.fillPolygon(ctx, vx, vy, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.22));
        UiKit.strokePolygon(ctx, vx, vy, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
        for (int i = 0; i < 5; i++) {
            ctx.fill((int) vx[i] - 1, (int) vy[i] - 1, (int) vx[i] + 2, (int) vy[i] + 2, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
        }
        // Labels.
        for (int i = 0; i < 5; i++) {
            double ang = -Math.PI / 2.0 + i * (Math.PI * 2.0 / 5.0);
            int lx = (int) Math.round(cx + Math.cos(ang) * (R + 4));
            int ly = (int) Math.round(cy + Math.sin(ang) * (R + 2));
            int tw = FableClient.MC.font.width(labels[i]);
            int drawX = lx - tw / 2;
            int drawY = ly - 4;
            if (Math.cos(ang) > 0.35) drawX = lx + 1;
            else if (Math.cos(ang) < -0.35) drawX = lx - tw - 1;
            ctx.drawString(FableClient.MC.font, labels[i], drawX, drawY,
                    ColorUtil.withAlpha(ClickGui.MUTED, alpha), false);
        }
    }

    // -- helpers -----------------------------------------------------------------

    private int[] segRect = null;

    /** Handle a left click; returns true if consumed. */
    public boolean mouseClicked(double mouseX, double mouseY, int button, int sw, int sh) {
        if (button != 0 || this.segRect == null) {
            return false;
        }
        int segX = this.segRect[0], segY = this.segRect[1], segW = this.segRect[2], segH = this.segRect[3];
        int[] values = { this.segRect[4], this.segRect[5], this.segRect[6] };
        for (int i = 0; i < 3; i++) {
            int sx = segX + i * (segW + 2);
            if (mouseX >= sx && mouseX <= sx + segW && mouseY >= segY && mouseY <= segY + segH) {
                this.rangeDays = values[i];
                return true;
            }
        }
        return false;
    }

    private static String playerName() {
        try {
            if (FableClient.MC.player != null) {
                return FableClient.MC.player.getName().getString();
            }
        } catch (Throwable ignored) {
        }
        return "Unknown Player";
    }

    private static String licenseText() {
        try {
            LicenseManager.LicenseState s = FableClient.LICENSE == null ? null : FableClient.LICENSE.getState();
            if (s == LicenseManager.LicenseState.VALID) return "ACTIVE";
            if (s == LicenseManager.LicenseState.ACTIVATION_REQUIRED) return "ACTIVATE";
            return "-";
        } catch (Throwable t) {
            return "-";
        }
    }

    private static String shortSince(String iso) {
        try {
            LocalDate d = LocalDate.parse(iso);
            return d.format(DateTimeFormatter.ofPattern("MMM ''yy"));
        } catch (Exception e) {
            return "-";
        }
    }

    private void dashLine(GuiGraphics ctx, int x0, int y, int x1, int y1, int color) {
        int dash = 5, gap = 3;
        int x = x0;
        while (x < x1) {
            int end = Math.min(x + dash, x1);
            UiKit.line(ctx, x, y, end, y, color);
            x += dash + gap;
        }
    }

    private void drawScaled(GuiGraphics ctx, String text, int centerX, int y, float scale, int color, boolean shadow) {
        var matrices = ctx.pose();
        matrices.pushMatrix();
        matrices.translate((float) centerX, (float) y);
        matrices.scale(scale, scale);
        int tw = FableClient.MC.font.width(text);
        ctx.drawString(FableClient.MC.font, text, -tw / 2, 0, color, shadow);
        matrices.popMatrix();
    }
}
