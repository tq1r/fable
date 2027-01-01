package dev.fable.client.gui.nano;

import dev.fable.Fable;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal NanoVG wrapper for Fable's GUI: one GL3 context attached to
 * Minecraft's OpenGL context, bundled Inter + Monocraft fonts, shape/text primitives,
 * and full GL state save/restore around every frame (NanoVG touches
 * blending, stencil, VAOs, buffers and programs, and Minecraft's own
 * cached state must survive it). Created lazily on the render thread and
 * only when an OpenGL context is actually current — with the Vulkan
 * backend there is none, and NanoVG is disabled instead of crashing.
 */
public final class NanoUi {
	public static final int ALIGN_LEFT = NanoVG.NVG_ALIGN_LEFT;
	public static final int ALIGN_CENTER = NanoVG.NVG_ALIGN_CENTER;
	public static final int ALIGN_RIGHT = NanoVG.NVG_ALIGN_RIGHT;
	public static final int ALIGN_TOP = NanoVG.NVG_ALIGN_TOP;
	public static final int ALIGN_MIDDLE = NanoVG.NVG_ALIGN_MIDDLE;

	public static final String FONT_REGULAR = "inter-regular";
	public static final String FONT_MEDIUM = "inter-medium";
	public static final String FONT_SEMIBOLD = "inter-semibold";
	public static final String FONT_MONO = "monocraft";
	public static final String FONT_MONO_BOLD = "monocraft-bold";
	public static final String FONT_MC = "mc-regular";
	public static final String FONT_MC_BOLD = "mc-semibold";

	/** GUI font choice: true = Monocraft (Aspirin style), false = clean sans ("Minecraft" in the UI). */
	private static boolean monocraft = true;

	public static String monoFont() {
		return monocraft ? FONT_MONO : FONT_MC;
	}

	public static String monoBoldFont() {
		return monocraft ? FONT_MONO_BOLD : FONT_MC_BOLD;
	}

	public static boolean usingMonocraft() {
		return monocraft;
	}

	public static void setUsingMonocraft(boolean value) {
		monocraft = value;
	}

	public static void toggleMonocraft() {
		monocraft = !monocraft;
	}

	private static final NanoUi INSTANCE = new NanoUi();

	private long vg;
	private boolean failed;
	private boolean inFrame;
	private boolean loggedUnavailable;

	private final NVGColor tempColor = NVGColor.calloc();
	private final float[] bounds = new float[4];
	private final List<ByteBuffer> fontBuffers = new ArrayList<>();

	private final IntBuffer prevViewport = MemoryUtil.memAllocInt(4);
	private final IntBuffer prevScissorBox = MemoryUtil.memAllocInt(4);
	private final ByteBuffer prevColorMask = MemoryUtil.memAlloc(4);
	private int prevDrawFbo, prevReadFbo, prevVao, prevProgram;
	private int prevArrayBuffer, prevElementBuffer, prevPixelUnpackBuffer;
	private int prevActiveTexture, prevTexture2d, prevSampler0;
	private int prevUnpackAlignment, prevUnpackRowLength, prevUnpackSkipPixels, prevUnpackSkipRows;
	private boolean prevBlend, prevCullFace, prevDepthTest, prevStencilTest, prevScissorTest;
	private int prevBlendSrcRgb, prevBlendDstRgb, prevBlendSrcAlpha, prevBlendDstAlpha;
	private int prevStencilWritemask;

	private NanoUi() {
	}

	public static NanoUi get() {
		return INSTANCE;
	}

	/** True once NanoVG creation/loading has failed (GUI falls back to GuiGraphics). */
	public boolean isUnavailable() {
		return this.failed;
	}

	/** Cheap probe: is an OpenGL context current on this thread right now? */
	public static boolean glContextAvailable() {
		try {
			return GLFW.glfwGetCurrentContext() != 0L;
		} catch (Throwable t) {
			return false;
		}
	}

	// ------------------------------------------------------------ lifecycle

	private boolean ensureContext() {
		if (this.failed) {
			return false;
		}
		if (this.vg != 0L) {
			return true;
		}
		try {
			if (GLFW.glfwGetCurrentContext() == 0L) {
				this.failed = true;
				Fable.LOGGER.error("[Fable] NanoVG unavailable: no OpenGL context is current "
					+ "(Vulkan backend?). GUI drawing is disabled.");
				return false;
			}
			this.vg = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS | NanoVGGL3.NVG_STENCIL_STROKES);
			if (this.vg == 0L) {
				this.failed = true;
				Fable.LOGGER.error("[Fable] NanoVG context creation failed. GUI drawing is disabled.");
				return false;
			}
			loadFont(FONT_REGULAR, "Inter-Regular.ttf");
			loadFont(FONT_MEDIUM, "Inter-Medium.ttf");
			loadFont(FONT_SEMIBOLD, "Inter-SemiBold.ttf");
			if (!loadFont(FONT_MONO, "Monocraft.ttf")) {
				loadFont(FONT_MONO, "Inter-Regular.ttf");
			}
			if (!loadFont(FONT_MONO_BOLD, "Monocraft-Bold.ttf")) {
				loadFont(FONT_MONO_BOLD, "Inter-SemiBold.ttf");
			}
			loadFont(FONT_MC, "Inter-Regular.ttf");
			loadFont(FONT_MC_BOLD, "Inter-SemiBold.ttf");
			return true;
		} catch (Throwable t) {
			this.failed = true;
			Fable.LOGGER.error("[Fable] NanoVG initialisation failed; GUI drawing disabled.", t);
			return false;
		}
	}

	private boolean loadFont(String name, String file) {
		String path = "/assets/fable/fonts/" + file;
		try (InputStream is = NanoUi.class.getResourceAsStream(path)) {
			if (is == null) {
				Fable.LOGGER.error("[Fable] bundled font missing: {}", path);
				return false;
			}
			byte[] bytes = is.readAllBytes();
			ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
			buffer.put(bytes).flip();
			this.fontBuffers.add(buffer);
			if (NanoVG.nvgCreateFontMem(this.vg, name, buffer, false) < 0) {
				Fable.LOGGER.error("[Fable] NanoVG could not register font {}", name);
				return false;
			}
			return true;
		} catch (IOException e) {
			Fable.LOGGER.error("[Fable] failed reading font {}", path, e);
			return false;
		}
	}

	// ------------------------------------------------------------ frame

	public boolean beginFrame(float logicalW, float logicalH, float pixelRatio, int fbW, int fbH) {
		if (!ensureContext()) {
			return false;
		}
		saveGlState();
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		GL11.glViewport(0, 0, fbW, fbH);
		GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
		GL33.glBindSampler(0, 0);
		NanoVG.nvgBeginFrame(this.vg, Math.max(1, Math.round(logicalW)), Math.max(1, Math.round(logicalH)), pixelRatio);
		this.inFrame = true;
		return true;
	}

	public void endFrame() {
		if (!this.inFrame) {
			return;
		}
		try {
			GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
			GL33.glBindSampler(0, 0);
			NanoVG.nvgEndFrame(this.vg);
		} finally {
			this.inFrame = false;
			restoreGlState();
		}
	}

	/**
	 * Begin a frame drawing into whatever framebuffer Minecraft currently
	 * has bound (no explicit FBO bind / viewport change) — mirrors the old
	 * Aspirin NVGRenderer, which drew inline during Screen.render so the
	 * extracted GuiGraphics pass lands on top. GL state is still saved and
	 * restored by {@link #endFrame()}.
	 */
	public boolean beginFrameInline(float logicalW, float logicalH, float pixelRatio) {
		if (!ensureContext()) {
			return false;
		}
		saveGlState();
		GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
		GL33.glBindSampler(0, 0);
		NanoVG.nvgBeginFrame(this.vg, Math.max(1, Math.round(logicalW)), Math.max(1, Math.round(logicalH)), pixelRatio);
		this.inFrame = true;
		return true;
	}

	// ------------------------------------------------------------ transform / clip

	public void save() {
		NanoVG.nvgSave(this.vg);
	}

	public void restore() {
		NanoVG.nvgRestore(this.vg);
	}

	public void translate(float x, float y) {
		NanoVG.nvgTranslate(this.vg, x, y);
	}

	public void scale(float x, float y) {
		NanoVG.nvgScale(this.vg, x, y);
	}

	public void globalAlpha(float alpha) {
		NanoVG.nvgGlobalAlpha(this.vg, alpha);
	}

	public void scissor(float x, float y, float w, float h) {
		NanoVG.nvgIntersectScissor(this.vg, x, y, Math.max(0.0f, w), Math.max(0.0f, h));
	}

	// ------------------------------------------------------------ shapes

	/** Fill a rect whose bottom corners are rounded (top corners square). */
	public void roundedBottomRect(float x, float y, float w, float h, float r, int argb) {
		float right = x + w;
		float bottom = y + h;
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgMoveTo(this.vg, x, y);
		NanoVG.nvgLineTo(this.vg, right, y);
		NanoVG.nvgLineTo(this.vg, right, bottom - r);
		// Bottom-right corner: quarter arc approximated with segments.
		for (int i = 1; i <= 6; i++) {
			double a = (i / 6.0) * Math.PI / 2.0;
			NanoVG.nvgLineTo(this.vg,
				(right - r) + (float) Math.cos(a) * r,
				(bottom - r) + (float) Math.sin(a) * r);
		}
		NanoVG.nvgLineTo(this.vg, x + r, bottom);
		// Bottom-left corner.
		for (int i = 1; i <= 6; i++) {
			double a = Math.PI / 2.0 + (i / 6.0) * Math.PI / 2.0;
			NanoVG.nvgLineTo(this.vg,
				(x + r) + (float) Math.cos(a) * r,
				(bottom - r) + (float) Math.sin(a) * r);
		}
		NanoVG.nvgClosePath(this.vg);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgFill(this.vg);
	}

	public void roundedRect(float x, float y, float w, float h, float r, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgRoundedRect(this.vg, x, y, w, h, r);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgFill(this.vg);
	}

	public void roundedRectPath(float x, float y, float w, float h, float r) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgRoundedRect(this.vg, x, y, w, h, r);
	}

	public void rect(float x, float y, float w, float h, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgRect(this.vg, x, y, w, h);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgFill(this.vg);
	}

	public void roundedRectOutline(float x, float y, float w, float h, float r, float strokeW, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgRoundedRect(this.vg, x, y, w, h, r);
		NanoVG.nvgStrokeWidth(this.vg, strokeW);
		NanoVG.nvgStrokeColor(this.vg, color(argb));
		NanoVG.nvgStroke(this.vg);
	}

	public void circle(float cx, float cy, float r, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgCircle(this.vg, cx, cy, r);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgFill(this.vg);
	}

	/**
	 * Soft box-gradient glow behind a rounded rect (Aspirin's NVGRenderer.glow):
	 * solid-ish color inside the rect fading out over {@code spread} px.
	 */
	public void glow(float x, float y, float w, float h, float radius, float spread, int argb) {
		try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
			NVGPaint paint = NVGPaint.malloc(stack);
			NVGColor inner = color(argb);
			// Copy inner (color() reuses a shared temp) then build the transparent twin.
			byte ir = inner.r(), ig = inner.g(), ib = inner.b(), ia = inner.a();
			NVGColor outer = NVGColor.calloc(stack);
			outer.r(ir).g(ig).b(ib).a((byte) 0);
			NVGColor innerCopy = NVGColor.calloc(stack);
			innerCopy.r(ir).g(ig).b(ib).a(ia);
			NanoVG.nvgBoxGradient(this.vg, x, y, w, h, radius, spread * 2.0f, innerCopy, outer, paint);
			NanoVG.nvgBeginPath(this.vg);
			NanoVG.nvgRoundedRect(this.vg, x - spread, y - spread, w + spread * 2.0f, h + spread * 2.0f, radius + spread);
			NanoVG.nvgFillPaint(this.vg, paint);
			NanoVG.nvgFill(this.vg);
		}
	}

	public void circleOutline(float cx, float cy, float r, float strokeW, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgCircle(this.vg, cx, cy, r);
		NanoVG.nvgStrokeWidth(this.vg, strokeW);
		NanoVG.nvgStrokeColor(this.vg, color(argb));
		NanoVG.nvgStroke(this.vg);
	}

	public void ellipse(float cx, float cy, float rx, float ry, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgEllipse(this.vg, cx, cy, rx, ry);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgFill(this.vg);
	}

	public void ellipseOutline(float cx, float cy, float rx, float ry, float strokeW, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgEllipse(this.vg, cx, cy, rx, ry);
		NanoVG.nvgStrokeWidth(this.vg, strokeW);
		NanoVG.nvgStrokeColor(this.vg, color(argb));
		NanoVG.nvgStroke(this.vg);
	}

	public void line(float x1, float y1, float x2, float y2, float strokeW, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgMoveTo(this.vg, x1, y1);
		NanoVG.nvgLineTo(this.vg, x2, y2);
		NanoVG.nvgStrokeWidth(this.vg, strokeW);
		NanoVG.nvgStrokeColor(this.vg, color(argb));
		NanoVG.nvgStroke(this.vg);
	}

	/** Stroked polyline; {@code points} are x,y pairs. */
	public void polyline(float[] points, boolean closed, float strokeW, int argb) {
		if (points.length < 4) {
			return;
		}
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgMoveTo(this.vg, points[0], points[1]);
		for (int i = 2; i + 1 < points.length; i += 2) {
			NanoVG.nvgLineTo(this.vg, points[i], points[i + 1]);
		}
		if (closed) {
			NanoVG.nvgClosePath(this.vg);
		}
		NanoVG.nvgStrokeWidth(this.vg, strokeW);
		NanoVG.nvgStrokeColor(this.vg, color(argb));
		NanoVG.nvgStroke(this.vg);
	}

	public void polygon(float[] points, int argb) {
		if (points.length < 6) {
			return;
		}
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgMoveTo(this.vg, points[0], points[1]);
		for (int i = 2; i + 1 < points.length; i += 2) {
			NanoVG.nvgLineTo(this.vg, points[i], points[i + 1]);
		}
		NanoVG.nvgClosePath(this.vg);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgFill(this.vg);
	}

	public void arc(float cx, float cy, float r, float a0, float a1, float strokeW, int argb) {
		NanoVG.nvgBeginPath(this.vg);
		NanoVG.nvgArc(this.vg, cx, cy, r, a0, a1, NanoVG.NVG_CW);
		NanoVG.nvgStrokeWidth(this.vg, strokeW);
		NanoVG.nvgStrokeColor(this.vg, color(argb));
		NanoVG.nvgStroke(this.vg);
	}

	// ------------------------------------------------------------ text

	public void text(String font, float size, float x, float y, String s, int argb, int align) {
		if (s == null || s.isEmpty()) {
			return;
		}
		NanoVG.nvgFontFace(this.vg, font);
		NanoVG.nvgFontSize(this.vg, size);
		NanoVG.nvgTextAlign(this.vg, align);
		NanoVG.nvgFillColor(this.vg, color(argb));
		NanoVG.nvgText(this.vg, x, y, s);
	}

	public void textLeft(String font, float size, float x, float y, String s, int argb) {
		text(font, size, x, y, s, argb, ALIGN_LEFT | ALIGN_TOP);
	}

	/** Vertically centered at {@code cy}. */
	public void textMid(String font, float size, float x, float cy, String s, int argb, int alignH) {
		text(font, size, x, cy, s, argb, alignH | ALIGN_MIDDLE);
	}

	public float textWidth(String font, float size, String s) {
		if (s == null || s.isEmpty() || !ensureContext()) {
			return 0.0f;
		}
		NanoVG.nvgFontFace(this.vg, font);
		NanoVG.nvgFontSize(this.vg, size);
		NanoVG.nvgTextAlign(this.vg, ALIGN_LEFT | ALIGN_TOP);
		return NanoVG.nvgTextBounds(this.vg, 0.0f, 0.0f, s, this.bounds);
	}

	// ------------------------------------------------------------ color / state

	private NVGColor color(int argb) {
		float a = ((argb >>> 24) & 0xFF) / 255.0f;
		float r = ((argb >>> 16) & 0xFF) / 255.0f;
		float g = ((argb >>> 8) & 0xFF) / 255.0f;
		float b = (argb & 0xFF) / 255.0f;
		return NanoVG.nvgRGBAf(r, g, b, a, this.tempColor);
	}

	private void saveGlState() {
		this.prevDrawFbo = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
		this.prevReadFbo = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		this.prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
		this.prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		this.prevArrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
		this.prevElementBuffer = GL15.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
		this.prevPixelUnpackBuffer = GL21.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);

		this.prevActiveTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
		GL13.glActiveTexture(GL13.GL_TEXTURE0);
		this.prevTexture2d = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		this.prevSampler0 = GL33.glGetInteger(GL33.GL_SAMPLER_BINDING);

		this.prevUnpackAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
		this.prevUnpackRowLength = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
		this.prevUnpackSkipPixels = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
		this.prevUnpackSkipRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);

		this.prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
		this.prevBlendSrcRgb = GL14.glGetInteger(GL14.GL_BLEND_SRC_RGB);
		this.prevBlendDstRgb = GL14.glGetInteger(GL14.GL_BLEND_DST_RGB);
		this.prevBlendSrcAlpha = GL14.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
		this.prevBlendDstAlpha = GL14.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

		this.prevCullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		this.prevDepthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		this.prevStencilTest = GL11.glIsEnabled(GL11.GL_STENCIL_TEST);
		this.prevStencilWritemask = GL11.glGetInteger(GL11.GL_STENCIL_WRITEMASK);
		this.prevScissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

		this.prevScissorBox.clear();
		GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, this.prevScissorBox);
		this.prevColorMask.clear();
		GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, this.prevColorMask);
		this.prevViewport.clear();
		GL11.glGetIntegerv(GL11.GL_VIEWPORT, this.prevViewport);
	}

	private void restoreGlState() {
		GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.prevDrawFbo);
		GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, this.prevReadFbo);
		GL20.glUseProgram(this.prevProgram);
		GL30.glBindVertexArray(this.prevVao);
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, this.prevArrayBuffer);
		GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, this.prevElementBuffer);
		GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, this.prevPixelUnpackBuffer);

		GL13.glActiveTexture(GL13.GL_TEXTURE0);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.prevTexture2d);
		GL33.glBindSampler(0, this.prevSampler0);
		GL13.glActiveTexture(this.prevActiveTexture);

		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, this.prevUnpackAlignment);
		GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, this.prevUnpackRowLength);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, this.prevUnpackSkipPixels);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, this.prevUnpackSkipRows);

		setCap(GL11.GL_BLEND, this.prevBlend);
		GL14.glBlendFuncSeparate(this.prevBlendSrcRgb, this.prevBlendDstRgb,
			this.prevBlendSrcAlpha, this.prevBlendDstAlpha);
		setCap(GL11.GL_CULL_FACE, this.prevCullFace);
		setCap(GL11.GL_DEPTH_TEST, this.prevDepthTest);
		setCap(GL11.GL_STENCIL_TEST, this.prevStencilTest);
		GL11.glStencilMask(this.prevStencilWritemask);
		setCap(GL11.GL_SCISSOR_TEST, this.prevScissorTest);
		GL11.glScissor(this.prevScissorBox.get(0), this.prevScissorBox.get(1),
			this.prevScissorBox.get(2), this.prevScissorBox.get(3));
		GL11.glColorMask(this.prevColorMask.get(0) != 0, this.prevColorMask.get(1) != 0,
			this.prevColorMask.get(2) != 0, this.prevColorMask.get(3) != 0);
		GL11.glViewport(this.prevViewport.get(0), this.prevViewport.get(1),
			this.prevViewport.get(2), this.prevViewport.get(3));
	}

	private static void setCap(int cap, boolean enabled) {
		if (enabled) {
			GL11.glEnable(cap);
		} else {
			GL11.glDisable(cap);
		}
	}
}
