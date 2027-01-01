package dev.fable.client.modules.client;

import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.util.FontManager;

/**
 * FontModule — global font selector for Fable UI.
 *
 * Options:
 *   Minecraft  — vanilla MC font (default, always available)
 *   Monocraft  — bundled Monocraft pixel-art font resource
 *
 * The selected font applies immediately to all Fable-owned text surfaces
 * that query FontManager. Vanilla world/entity text is untouched.
 */
public final class FontModule extends Module {

	public final CycleSetting font = new CycleSetting("Font",
			"Which font to use for Fable Client UI text.",
			new String[] { "Minecraft", "Monocraft" }, 0);

	public FontModule() {
		super("Font", "Switch the Fable Client UI font.", Category.THEME);
		this.addSetting(this.font);
		// Apply default font on init
		FontManager.setFont(this.font.getSelected());
	}

	@Override
	protected void onEnable() {
		FontManager.setFont(this.font.getSelected());
	}

	@Override
	protected void onDisable() {
		// Reset to Minecraft font when disabled
		FontManager.setFont("Minecraft");
	}

	/**
	 * Applies the current font setting immediately to all Fable UI.
	 */
	public void onFontChanged() {
		FontManager.setFont(this.font.getSelected());
	}
}
