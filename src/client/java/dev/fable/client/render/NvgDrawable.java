package dev.fable.client.render;

import dev.fable.client.render.nanovg.NVGRenderer;

public interface NvgDrawable {
	void renderNvg(NVGRenderer vg, float mouseX, float mouseY, float uiWidth, float uiHeight);
}
