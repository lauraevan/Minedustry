# Port status

## Implemented in the workbench

- [x] Exact current Mindustry + Arc source pins.
- [x] Mindustry's native `localArc` composite-build path used for patched Arc.
- [x] TeaVM 0.15 primary browser target.
- [x] Official historical Arc browser backend recovered as source reference.
- [x] TeaVM WebGL bridge generated from Anuken's official `GwtGL20` implementation.
- [x] Current Arc `Application`, `Graphics`, `Input`, `Files`, settings and asset boundaries mapped to browser implementations.
- [x] Browser input feeds current Arc `InputEventQueue`/`KeyboardDevice` path.
- [x] Browser asset pack + synchronous internal `Fi` reads.
- [x] localStorage-backed writable VFS for settings/small saves.
- [x] Current Arc native loader disabled so Pixmap uses its pure-Java PNG path.
- [x] Native SoLoud removed from browser translation graph (first milestone muted).
- [x] Runtime FreeType replaced by build-time JVM font baking.
- [x] Main-thread sleep disabled on web.
- [x] Mindustry async/pathfinder/fog worker-thread paths serialized for first browser milestone.
- [x] Java/JAR mod/Rhino execution isolated from browser target.
- [x] Offline `NetProvider` (no fake raw-socket multiplayer).
- [x] TeaVM reflection policy narrowed to fields + constructors (broad class-name lookup retained for first runtime pass).
- [x] TeaVM substitution policy reduced to 6 native/JVM-only boundaries; real Platform/ContentParser/MapObjectivesDialog retained.
- [x] TeaVM service-provider generation is a hard pre-compile verification gate.
- [x] Exact official bleeding-edge Build 27630 reference recorded for the same pinned Mindustry commit.
- [x] User-supplied authorization for real assets/chunk data recorded without bundling private correspondence.
- [x] TeaVM route now retains current Mindustry `DataPatcher` instead of replacing it with a no-op/throwing browser shell; real patch behavior still awaits compiler/runtime validation.
- [x] Ready-to-run GitHub Actions compiler workflow included for a writable repo.
- [x] Default bootstrap ends by running a real `web-teavm:distWeb` compile.
- [x] Real Mindustry `:tools:pack` sprite generation is required before browser staging; normal + fallback `.aatls` files are hard-gated.
- [x] `:core:classes` generated `version.properties`, `locales`, and `basepartnames` are hard-gated before packing.
- [x] TeaVM `@Autoregistered` annotation processor is explicitly wired and generated SPI files are verified before JavaScript compilation.
- [x] Packaged virtual directories report `exists()==true` when child assets are present.
- [x] Touch-mobile browser detection selects Mindustry's mobile UI while keeping `ApplicationType.web`.
- [x] Browser text input bridge implemented for naming/search/chat-style text flows.
- [x] Browser file chooser supports real imports and Blob-download exports through Mindustry's existing `FileChooser` API.
- [x] TeaVM writable VFS uses versioned Base64 storage with legacy hex readback.
- [x] Muted first milestone omits raw audio payloads from the monolithic boot pack and skips audio-path probes while `Audio(false)` is active.

## Verified in headless Chromium (November 2026)

Observed against a real `web-teavm:distWeb` build served over HTTP, in Chromium with
SwiftShader WebGL:

- [x] `web-teavm:distWeb` compiles with zero TeaVM errors (also on the stock `ubuntu-latest` CI runner, ~6 min end to end).
- [x] All content loads ("Total time to load: ~17 s") and the real Mindustry title screen renders with the animated menu background.
- [x] Mouse and keyboard input drive the UI (Play submenu, Custom Game, map dialog, pause menu).
- [x] A real built-in map (Maze, Survival) launches: HUD, minimap, fog of war, tutorial hints, wave countdown.
- [x] WASD movement of the player ship.
- [x] Building: a mechanical drill placed on copper ore is constructed by the ship (core copper 200 -> 188) and mines copper.
- [x] Waves: calling the next wave spawns an enemy that pathfinds through the maze toward the core.
- [x] Save -> page reload -> Load Game restores the match (saves live in the localStorage VFS).
- [x] Map editor opens a built-in map with the full tool and block palettes.
- [x] HTTP works (community server list fetched).

## Acceptance gates still open

- [ ] Frame rate on real GPUs. Headless SwiftShader (CPU rendering, 4 cores) gives ~12 fps on the menu and ~7 fps in game, which says little about real hardware; measure on a desktop/phone browser.
- [ ] Full combat check: an enemy actually reaching and fighting turrets/core.
- [ ] Touch controls on iPad/iPhone; Safari and Firefox.
- [ ] Editor edit -> save -> play round trip; map import/export through the browser file chooser.
- [ ] 30-minute soak test for memory growth.
- [ ] Audio (WebAudio); currently muted by design.
- [ ] Multiplayer (would need a WebSocket relay; raw TCP/UDP is impossible in browsers).
- [ ] GPL source/credits beside any deployed build.
- [ ] Mods (JS/JAR mod execution is disabled in the browser build).
