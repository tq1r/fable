# Fable

A Fabric 1.21.11 client built primarily for 2b2t — quiet, fast, and
well-finished instead of a corny module dump.

**Status: v0.4.0 — Aspirin-style GUI rebuild.** Press **Right Shift**
in-game to open the Fable panel. The look is now copied from the old
Aspirin client source: warm monochrome theme (all 31 Aspirin theme
presets, switchable live in the Theme tab), Monocraft font, Aspirin pill
toggles/checkboxes/sliders/cycles/colors/keybind/text settings in a
floating settings panel — on Fable's own layout (sidebar, header with
search + sort, category tabs, 4-column module card grid). The full old
module catalog is in (59 modules with their exact settings/default
keybinds and a searchable Keybinds page): toggling, favorites,
filter/sort, settings editing, keybind capture and theme switching all
work as live GUI state, but modules have no gameplay effect yet and
Profiles/Friends/Waypoints/Edit HUD are placeholder pages. Gameplay
ports land module-by-module next.

**Getting the jar:** open the [Actions tab](../../actions), open the latest
**build** run, and download the `fable-1.21.11` artifact — inside is
`fable-0.4.0.jar`. Drop it **alone** in your `mods/` folder on a
Minecraft 1.21.11 profile with Fabric Loader ≥ 0.20.1: Fabric API
0.141.7 (+1.21.11) and NanoVG (LWJGL 3.3.3 + natives) are bundled inside
the Fable jar, so do **not** add a separate `fabric-api` jar (delete any
you already have). The GUI bind is rebindable in Options > Controls >
Fable. Fable also replaces the main menu with its own title screen
(FableTitleScreen via a setScreen mixin). If NanoVG cannot draw (e.g.
Vulkan backend — check `latest.log` for `[Fable] NanoVG ...` lines),
both screens fall back to a plain GuiGraphics renderer instead of
showing only the blurred background.

- 📐 [Design spec](docs/DESIGN.md) — GUI layout (Right Shift), visual system,
  profiles / friends / configs / waypoints, module catalog by category
  (Combat, Movement, Render incl. ESP, Player, World, HUD, Misc), 2b2t
  specifics, MVP scope, and the old-source migration plan.
- 🎨 GUI direction: Fable's sidebar + header + category tabs + card grid
  layout, skinned exactly like the old Aspirin client (warm monochrome
  theme presets, Monocraft, pill toggles, floating settings panel).
- 🧩 MVP target: ~35 finished modules, profiles with import/export/share
  codes, local friends list, waypoints, searchable keybinds screen, and a
  proper HUD editor.
