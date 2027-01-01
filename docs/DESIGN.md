# Fable — Design Spec

**Status: NanoVG GUI rebuilt in the old Aspirin style (v0.4.0).** Right
Shift opens the panel: Fable's sidebar/header/tabs/card-grid layout
skinned with the Aspirin client's exact visual system ported from its
source — warm monochrome `ThemePalette` (all 31 presets, live switching),
Monocraft font, Aspirin pill toggles and the floating settings panel
(checkbox/slider/cycle/color/keybind/text rows from `SettingRenderer`).
The module catalog (§5 as ported) now carries the old client's 59
modules with exact settings and default keybinds (`ModuleCatalog`);
toggling/editing/search/keybinds work as GUI state — gameplay effects
are ported module-by-module next. Profiles/friends/waypoints/HUD-edit
pages are placeholders.

**Target:** Fabric 1.21.11, built primarily for 2b2t (works fine elsewhere).
**Name:** Fable.

---

## 1. What Fable is (and isn't)

Fable is a quiet, fast, well-finished utility/PvP client for anarchy servers.
The bar is OneClient's polish taken seriously and stripped of the clutter —
not a rainbow cheat menu with 166 half-broken modules.

**Principles:**

1. **Quality over quantity.** ~35 finished modules beat 166 placeholder ones.
   Every module shown in the GUI must fully work, with working settings.
2. **Plain names, plain visuals.** `Totem Counter`, not `PopGodX`. No rainbow
   text, no giant watermark, no glow-spam, no meme fonts in the GUI.
3. **Boring where it counts.** Settings are sliders/toggles/mode lists that
   behave exactly like they look. Bind conflicts are flagged, not ignored.
4. **Server-aware, not server-locked.** 2b2t specifics (queue, coordinates,
   waypoints from pasted coords) are first-class, but nothing breaks on
   another Fabric server.
5. **Local-first.** Profiles, friends, waypoints live in `config/fable/` as
   readable JSON. No account, no cloud, no telemetry. Sharing = export file
   or share code.

## 2. Stack (decided when the old source lands)

| Piece | Plan |
|---|---|
| Minecraft / Loader | 1.21.11, current Fabric Loader + Fabric API |
| Language | Java 21, Gradle + Fabric Loom |
| Mappings | Match the old source first; migrate to Mojang mappings only if needed |
| Event system | Keep the old source's bus if it's sane — don't rewrite for its own sake |
| Mixins | Minimal, grouped (`mixin/render`, `mixin/network`, …), one job each |
| Config | Gson JSON under `config/fable/` (profiles, friends, waypoints, global) |

Package layout when code starts:

```
dev.fable.client
├── FableClient            entrypoint, owns the managers
├── core                   ModuleManager, ProfileManager, FriendManager,
│                          WaypointManager, KeybindManager, notifications
├── module/                base Module + Setting types, then one subpackage
│   ├── combat/            per category (§5)
│   ├── render/
│   ├── movement/
│   ├── player/
│   ├── world/
│   ├── hud/
│   └── misc/
├── gui                    ClickGUI (Right Shift), HUD editor, profiles,
│                          friends, keybinds screens
├── hud                    HudElement base + elements
├── mixin
└── util                   render helpers, math, chat, inventory
```

A module is: name, plain description, category, icon, settings registered in
its constructor, enable/disable/toggle-with-bind, and hooks for tick/render.
Settings are typed (`BoolSetting`, `NumberSetting` slider, `ColorSetting`,
`ModeSetting`, `KeybindSetting`, multi-select lists for ESP target types).
The GUI renders settings generically from those types — adding a module never
means hand-building UI.

## 3. The Right Shift GUI — layout from the screenshot, Fable's skin

`Right Shift` toggles it. Layout is borrowed from the OneClient screenshot
(sidebar + header + tab row + card grid); colors, branding, and density are
ours. It is a centered panel over a dimmed game, not a fullscreen takeover.

```
┌────────────┬────────────────────────────────────────────────────────┐
│ FABLE      │ ← →   Modules            [Filter mods____] [Sort ▾] × │
│ ⌕ Search   │ All  Favorites  Combat  Render  Player  World  HUD …  │
│  Ctrl+K    ├────────────────────────────────────────────────────────┤
│            │ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐       │
│ ▸ Modules  │ │  ☆      │ │         │ │         │ │         │       │
│ ▸ Profiles │ │   ◈     │ │   ◈     │ │   ◈     │ │   ◈     │       │
│ ▸ Friends  │ │         │ │         │ │         │ │         │       │
│ ▸ Keybinds │ │ ESP     │ │ Waypoints│ │ Totems │ │ Freecam │       │
│ ▸ Waypoints│ └─────────┘ └─────────┘ └─────────┘ └─────────┘       │
│            │ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐       │
│ CLIENT     │ │  …      │ │  …      │ │  …      │ │  …      │       │
│  General   │ └─────────┘ └─────────┘ └─────────┘ └─────────┘       │
│  Edit HUD  │                                                        │
│ ┌────────┐ │                                                        │
│ │ user   │ │                                                        │
│ │ 1.21.11│ │                                                        │
│ └────────┘ │                                                        │
└────────────┴────────────────────────────────────────────────────────┘
```

**Sidebar (left, ~230px scaled):**
- `FABLE` wordmark top-left. No logo image needed; set in the GUI font.
- Search box (`Ctrl+K` focuses it) — filters modules by name everywhere.
- Primary nav: **Modules, Profiles, Friends, Keybinds, Waypoints**.
- `CLIENT` section: **General** (theme/accent, GUI scale, keybinds for the
  menu/HUD editor, panic key), **Edit HUD** with its `Right Shift`-style hint
  chip. Edit-HUD opens the draggable HUD overlay instead of a screen.
- Bottom profile card: current username, `Fabric 1.21.11`, active profile
  name. Clicking it opens the account/profile area later; inert in MVP.

**Main panel:**
- Header: back/forward arrows (screen history), screen title, then on the
  right: filter field (live-filters the grid), sort dropdown
  (*Recommended order / A–Z / Recently used* — same idea as the screenshot),
  close `×`. `Esc` also closes.
- Category tab row under the header with counts:
  `All 35 · ★ Favorites 3 · Combat 6 · Movement 5 · Render 9 · Player 6 ·
  World 4 · HUD 8 · Misc 5` (counts fill in from the real catalog).
  Active tab gets a single accent underline — that's the only accent flourish.
- **Card grid:** 4 columns on a normal window, fluid with GUI scale.
  Each card: favorite star (top-left, click to pin), `enabled` dot
  (top-right, accent when on), one consistent line icon centered, module
  name at the bottom. **Enabled ≠ salmon bar.** In Fable an enabled module
  gets an accent border + filled dot; the name strip stays neutral. That's
  the visible difference from copying the screenshot.
- Clicking a card opens the **detail panel** (replaces the grid, arrow back
  returns): description in one sentence, big enable toggle, bind row
  ("None — click to set", conflicts shown in red text), then settings grouped
  logically (e.g. ESP → *Players / Storage / Items / Beds* sections), and a
  per-module "Reset to default". A module with no settings shows just that —
  no fake sliders.

**Visual system:**
- Background `#17181D`, panels `#1F2027`, cards `#262832`, 1px borders at
  ~6% white, 10–12px corner radius, soft shadow. No gradients, no blur
  (blur costs FPS on 2b2t and looks dated fast).
- Text `#E8E9EE`, muted `#9A9DA8`. One accent, user-configurable in General;
  default is a warm amber `#E3A33C` — deliberately *not* OneClient's coral,
  not cheat-client purple/blue. Fable = storybook name, warm accent, grown-up UI.
- Font: Inter (bundled) for GUI; HUD numbers use a clean tabular variant so
  coordinates/FPS don't jitter.
- Icons: one line-icon set at 24px, drawn once, reused in cards and HUD.
  No per-module pixel-art icons like the screenshot's cobble/crystal images.

**Behavior details that make it feel pro:**
- Search highlights matches and searches setting names too ("tracer" finds ESP).
- Favorites tab is one click from anywhere; favoriting is per-profile.
- Grid scrolls smoothly with a slim scrollbar; last tab/search/scroll position
  is remembered per session.
- Every control is keyboard reachable: arrows move card focus, `Enter` opens,
  `Space` toggles, `F` favorites.

## 4. Beyond modules: profiles, friends, configs, waypoints

These are built into the sidebar as first-class screens, not buried settings.

### Profiles (= user-facing configs)
One system, two words avoided to prevent confusion: a **profile** is the
whole setup — module states, settings, binds, favorites, HUD layout, accent.
Stored as `config/fable/profiles/<name>.json`.

- Create / duplicate / rename / delete, with modified timestamps shown.
- **Export** to a `.fable.json` file and **import** by file or pasteable
  share code (base64 of the same JSON) — this is how configs get shared.
- Optional auto-load rule: "load when joining 2b2t" (server address match),
  so the anarchy setup applies itself and a vanilla-friendly profile applies
  elsewhere.
- `default` profile always exists and can't be deleted. Reset-to-default per
  module and per profile.
- Global settings (accent, GUI scale, menu binds, friends, waypoints) live
  outside profiles in `config/fable/global.json` — switching profiles never
  loses your friends list.

### Friends
Local list, `config/fable/friends.json`. Add by exact username, optional note.

- Friends render differently everywhere: distinct ESP/tracer color, name tag
  marker, excluded from any auto-target module, listed in a slim HUD panel
  when online/on-server (the screenshot's party list is the reference, minus
  the clutter).
- Friends screen in the GUI: search, add/remove, note edit, jump-to
  waypoint if you have one saved for them.
- No friend requests, no social graph, no login. It's a list you own.

### Waypoints
The 2b2t feature people actually need.

- Create from current position, or paste `x y z` / `x y z, dimension` text.
- Name, color, dimension, optional note; folders are overkill — groups are
  just a tag field (`Base`, `Stash`, `Spawn`, ` highways`…).
- Shared/exportable with profiles optionally (per-waypoint checkbox) so a
  config share can include base coords — off by default, coords are private.
- Distance + direction shown in HUD/compass; ESP-style markers in Render.

### Keybinds screen
Searchable table of every bind (modules + GUI + HUD editor + panic), click a
row to rebind, duplicate binds highlighted with the conflicting module named,
`Unbind all` per category. This screen alone separates "good client" from
"corny client" — most cheat menus hide binds in a mess.

### Commands (V2)
Chat prefix (default `.fable`, configurable) for the 20% of things faster
than the GUI: `.toggle esp`, `.bind esp R`, `.profile load pvp`,
`.friend add name`, `.wp add Base`, `.help`. The GUI remains the source of
truth; commands just call the same managers.

### Account/session (Later)
Session switcher for alt accounts is expected on 2b2t but is a security- and
scope-heavy feature (token storage!). MVP: show current session only.
Never store passwords. Decide separately before touching this.

## 5. Module catalog — categories from your old client, cleaned up

Your old categories (ESP, Render, …) map into seven tabs. Names below are
final-style plain names; the port renames anything corny. **MVP** = ships in
v0.1; **V2** = after profiles/GUI are solid. The target is ~35 modules total.

### Combat
| Module | What it does | |
|---|---|---|
| Totem Counter | HUD: totems held + pops this fight/session | MVP |
| Pop List | Chat log of who popped, when | MVP |
| Auto Totem | Keeps a totem in offhand from inventory | MVP* |
| Criticals / Velocity | Fight-feel tweaks from old source, if they were good | V2 |
| Crystal / KillAura family | Only if the old source's versions port cleanly | V2 |

### Movement
| Module | What it does | |
|---|---|---|
| Sprint | Always sprint, clean toggle | MVP |
| NoFall | Damage-feel safety for travel | MVP |
| Velocity | Knockback control (old source) | V2 |
| Speed / Scaffold / Elytra tweaks | Port only proven-good ones | V2 |

### Render (ESP lives here, as one module with sections)
| Module | What it does | |
|---|---|---|
| ESP | Players, Storage (chests/shulkers/ender), Items, Beds — each a section with its own toggle, color, box/outline/name/distance settings. Friends overridden to friend color | MVP |
| Tracers | Lines to players/items, shares ESP target settings | MVP |
| Waypoints | In-world markers for your waypoint list | MVP |
| Block Highlight | Clean outline on the block you're looking at, compare to vanilla | MVP |
| Freecam | Detached camera, bounded distance, clear "back" state | MVP |
| Zoom | OptiFine-style scroll zoom with adjustable FOV | MVP |
| No Render | Hide overlays/fire/hurtcam selectively | MVP |
| Trajectories | Projectile path preview (pearl, arrow, pot) | V2 |
| Chams / Storage preview | Only if old ones were actually good | V2 |
| Fullbright | Replaced by gamma slider setting; keep if users expect it | V2 |

### Player
AutoEat, AutoTool, Refill, FastUse, ChestStealer, AutoArmor, NoRotate —
port the good ones from old source, MVP/V2 per maturity. Inventory-sort
helpers are genuinely useful on 2b2t; auto-discard garbage is not.

### World
| Module | What it does | |
|---|---|---|
| Coordinates HUD* | X/Y/Z + nether translation, in HUD tab instead | — |
| Queue / Server info | 2b2t queue position & ETA estimate, ping, TPS-ish readouts | MVP |
| Highway / coord tools | Paste coords → waypoint; direction-to-coords readout | MVP |
| AutoMine / Nuker / Follower | Port only if old versions were solid; high bug surface | V2 |

### HUD (elements, toggled like modules, placed in Edit HUD)
Coordinates (+overworld↔nether), FPS/Ping, Totem Counter, Armor (durability
bars), Potion Effects, Cooldowns, Keystrokes, Module List (clean, sorted by
name length, no glow), Target/Fight info, Friends (online list), Compass,
Queue status, Session stats (deaths, pops, play time). **MVP:** Coordinates,
FPS/Ping, Totems, Armor, Effects, Module List, Friends, Queue.
Rule: every HUD element is movable, scalable, and hideable per-profile;
neither watermark spam nor five overlapping text boxes.

### Misc / Utility
Chat settings (timestamps, coord-copy click, death-coords auto-waypoint
prompt), Notifications style, Discord RPC (off by default, V2), Cosmetics
cloak/cape if trivial (V2, accent-tinted, no rainbow mode), **Panic**
(instantly disables everything + closes GUI, for screenshots/streams —
re-enable only from a fresh GUI open).

## 6. 2b2t specifics worth building properly

These are the features that make Fable feel made-for-2b2t rather than a
generic menu with a new skin:

1. **Queue awareness** — position, estimated wait, and "you're in" alert
   (sound/notification toggle) in HUD + GUI header when on 2b2t.
2. **Death coords** — on death, coords are copied/logged and offered as a
   one-click waypoint (with dimension), so the walk-back is a waypoint away.
3. **Coord paste → waypoint** anywhere chat coords appear (click-to-save).
4. **Nether math** in Coordinates HUD (target coords convert both ways).
5. **Pop/totem fight logging** (Pop List + session stats) — the stat 2b2t
   players actually care about.
6. **Server-aware profiles** — 2b2t profile auto-loads on join (§4).

Out of scope deliberately: botting/alts automation, auto-login, anything
that needs a backend or account system, OY-scale module bloat.

## 7. Release shape

- **v0.1 (MVP):** GUI (grid + detail + search + favorites), profiles
  (create/export/import/share code), friends, waypoints, keybinds screen,
  HUD editor, and the MVP modules above. Solid on stock 2b2t.
- **v0.2:** Commands, remaining ported modules, trajectories, Discord RPC.
- **Later:** session switcher, cosmetics, config sharing polish.
  Nothing ships half-wired: a card in the grid with dead settings is worse
  than the card not existing.

## 8. Decisions needed from you before coding

1. Drop the old source in — then we inventory it: keep / fix / drop per module.
2. Mapping preference (keep old source's) and whether its event system stays.
3. Accent default (amber proposed) — or pick your color now.
4. Command prefix (`.fable` proposed).
5. Which old modules are non-negotiable keeps, and which categories/names
   you hate and want gone.
6. ESP as one module with sections (proposed) vs separate cards per type.

## 9. Migration plan for the old source (when you drop it in)

1. **Inventory first, port second.** Table every module/setting/mixin in the
   old source → map to §5 categories, mark keep/fix/drop. No code moves
   until that table is agreed.
2. **Strip the corny layer:** names, colors, watermarks, fonts, sounds.
   Keep any genuinely good logic underneath.
3. **Core swap:** module base + generic settings rendering (§2) replaces
   whatever per-module UI the old client had. Migrate settings declarations
   mechanically.
4. **Mixins one at a time** onto 1.21.11, compiling between each batch.
5. **GUI last but designed first:** build the §3 shell with placeholder-free
   empty states, wire profiles/friends/waypoints, then modules pour in.

*Auto Totem and similar combat automation marked MVP only if the old
source's version is proven; otherwise V2.*
