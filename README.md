# Fable

A Fabric 1.21.11 client built primarily for 2b2t — quiet, fast, and
well-finished instead of a corny module dump.

**Status: design phase — no client code yet.** The old client's source gets
ported into the structure below module-by-module once it's dropped in.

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
