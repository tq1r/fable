# Fable Client

Visual-only Minecraft 1.21 client (Fabric), rebuilt from the Bagel Client
1.21 source and renamed to Fable. Zero custom Minecraft/SMP packets.

## Build

```bash
./gradlew build
```

The mod jar lands in `build/libs/`. Fabric API and LWJGL NanoVG (+ natives)
are bundled Jar-in-Jar, so players only need Fabric Loader and the single
`fable-*.jar` in their `mods/` folder.

## License

Put your license key in `fable-key.txt` in the game directory (or on your
Desktop / `~/.fable/`). The client validates it against the auth backend on
launch.
