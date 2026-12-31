# Fable

A Fabric 1.21.11 client built primarily for 2b2t — quiet, fast, and
well-finished instead of a corny module dump.

**Status: test-skeleton build.** A minimal Fabric 1.21.11 mod (entrypoints
only — no GUI or modules yet) builds in GitHub Actions to prove the
toolchain. The old client's source gets ported into the structure below
module-by-module once it's dropped in.

**Getting the jar:** open the [Actions tab](../../actions), open the latest
**build** run, and download the `fable-1.21.11` artifact — inside is
`fable-0.1.1.jar`. Drop it **alone** in your `mods/` folder on a
Minecraft 1.21.11 profile with Fabric Loader ≥ 0.20.1: Fabric API
0.141.7 (+1.21.11) is bundled inside the Fable jar (Jar-in-Jar), so do
**not** add a separate `fabric-api` jar (delete any you already have).
It should load silently (watch for `[Fable]` in `latest.log`); the
Right Shift GUI does not exist yet.

- 📐 [Design spec](docs/DESIGN.md) — GUI layout (Right Shift), visual system,
  profiles / friends / configs / waypoints, module catalog by category
  (Combat, Movement, Render incl. ESP, Player, World, HUD, Misc), 2b2t
  specifics, MVP scope, and the old-source migration plan.
- 🎨 GUI direction: OneClient-style sidebar + header + category tabs + card
  grid — same layout idea, Fable's own skin (neutral cards, one configurable
  accent, plain module names, no watermark/rainbow clutter).
- 🧩 MVP target: ~35 finished modules, profiles with import/export/share
  codes, local friends list, waypoints, searchable keybinds screen, and a
  proper HUD editor.
