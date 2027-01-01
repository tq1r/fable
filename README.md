# Fable Client

Visual-only Minecraft 1.21.11 client (Fabric), rebuilt from the Bagel Client
1.21 source, ported to 1.21.11 and renamed to Fable. Zero custom
Minecraft/SMP packets.

## Build

```bash
./gradlew build
```

The mod jar lands in `build/libs/`. Fabric API and LWJGL NanoVG (+ natives)
are bundled Jar-in-Jar, so players only need Fabric Loader and the single
`fable-*.jar` in their `mods/` folder.

## License

Personal builds skip licensing entirely: `LicenseManager.PERSONAL_MODE = true`
(in `src/main/java/dev/fable/client/license/LicenseManager.java`) makes every
license check pass locally. No key file is needed, and the client makes no
calls to the auth backend - no validation, no session refresh, no heartbeat,
no update check. Flip it to `false` to restore the full key / HMAC / session
flow (`fable-key.txt` in the game directory, Desktop, or `~/.fable/`, validated
against the auth backend on launch).
