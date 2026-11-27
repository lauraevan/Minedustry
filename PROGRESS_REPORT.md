# Web port build progress — real compiler results

This records what was **actually executed against the real Gradle/TeaVM toolchain**,
not a static-structure check. Before this pass the kit had never resolved its
dependencies or run a compiler (its authors' environment had no outbound network).
The fixes below take it from "nothing compiles" to "the entire Java port and asset
pipeline build, and the TeaVM whole-program compiler runs."

## Environment used

- JDK 21, Gradle 9.3.1 (wrapper), Python 3.11, TeaVM 0.15.0.
- `github.com` and Maven Central reachable.
- `jitpack.io` and the Sonatype snapshot repo are **blocked by egress policy (HTTP 403)**.

## What now builds (verified, `BUILD SUCCESSFUL`)

| Stage | Task | Result |
|------|------|--------|
| Source pins | clone Mindustry + Arc at pinned SHAs | HEAD matches `e8bf80a…` exactly |
| Configuration | `:projects` | web + web-teavm wired, `localArc` composite build active |
| Base game | `:core:classes` | compiles (kapt annotation processing incl.) |
| Web module (Java) | `:web-teavm:compileJava` | **compiles** against current Arc/Mindustry + TeaVM |
| Sprites | `:tools:pack` | real sprite generator runs, atlases produced |
| Fonts | `:web-teavm:bakeWebFonts` | bitmap fonts baked on the JVM |
| Assets | `stageWebAssets` → `verifyPackedGameAssets` → `packWebAssets` | `assetpack.bin` produced |
| Extensions | `verifyTeaVMExtensions` | TeaVM SPI providers verified |
| **TeaVM analysis+codegen** | `:web-teavm:generateJavaScript` | runs the whole program with **no code errors**; only blocked by a hard memory ceiling — see below |

## Bugs fixed (durable, in the kit itself)

1. **`scripts/generate_teavm_gl.py` never produced a file.** Its GWT→TeaVM transform
   aborted on a leftover `Int32Array` token *before* writing `TeaVMGL20.java`, so the
   next step (`check_gl_surface.py`) crashed with `FileNotFoundError`. Two real defects
   underneath:
   - The typed-array-helper block replacement silently **swallowed the class
     constructor** (it sits between the typed-array fields and `getUniformLocation`),
     so the generated class had no `TeaVMGL20(WebGLRenderingContext)` and could not be
     constructed by `WebGraphics`.
   - The `GL_VIEWPORT` readback still called GWT's `getParameterv`. TeaVM exposes
     `WebGLRenderingContext.getParameter(int)→JSObject`; the fix casts to
     `org.teavm.jso.typedarrays.Int32Array`. `Int32Array` is a valid TeaVM type and is
     no longer treated as a forbidden GWT token.
   The generator now emits a clean, compiling bridge and still hard-fails on genuinely
   GWT-only leftovers.

2. **`web-teavm/.../WebGraphics.java` — `SystemCursor` moved in current Arc.** It is now
   `Graphics.Cursor.SystemCursor`, not `Graphics.SystemCursor`; both references updated
   to `Cursor.SystemCursor`.

3. **`:tools:pack` NPE — `Vars.mainExecutor is null`.** `patch_arc.py` nulls
   `arc.Core.executor` so the browser backend installs its own. That is correct for the
   web target, but it was too broad: the headless JVM sprite generator (`ImagePacker`)
   has no Arc backend, so `Vars.mainExecutor` (= `Core.executor`) stayed null and
   `Generators.run()` NPE'd, blocking the whole asset pipeline. Fixed in
   `patch_mindustry.py`: `ImagePacker.main` now installs the shared executor itself
   (a JVM build step may create real threads).

4. **TeaVM `generateJavaScript` crashed with an NPE during reflection analysis.**
   `MindustryReflectionPolicy` used `selectPackage("arc"/"mindustry", true)`, whose
   built-in `inPackage` predicate calls `cls.name()` with no null check. TeaVM's
   `DefaultReflectionSupplier.fillMembers` resolves a class name via
   `env.findClass(name)` and passes the result straight to the policy predicate — and
   that result is **null** whenever TeaVM cannot resolve a class name in the reflection
   graph, so the whole compile aborted:
   ```
   java.lang.NullPointerException: Cannot invoke "…IntrospectClass.name()" because "cls" is null
     at …SimpleReflectionPolicy.lambda$inPackage$26(SimpleReflectionPolicy.java:208)
     at …DefaultReflectionSupplier.fillMembers(DefaultReflectionSupplier.java:110)
     at …TeaVM.build(TeaVM.java:430)
   ```
   Fixed by replacing `selectPackage(...)` with `selectClasses(...)` and a **null-safe**
   predicate (an unresolvable class simply has no reflectable members). After this the
   compiler runs the entire whole-program pipeline — dependency analysis, optimization
   and codegen — with **zero code errors**.

5. **Reflection policy narrowed to fit memory.** The policy also enabled
   `foundByName()` across all of `arc.*`/`mindustry.*`, which force-retains every class
   (defeating dead-code elimination) to service dynamic `Class.forName`. That inflates
   the whole-program live set. It was removed: field + constructor reflection stays
   (demand-driven, only for reached classes), which is all a vanilla, offline, no-mod
   first boot needs (save/load keys content by numeric id, not class name). A later
   mod/runtime milestone can re-introduce a narrowed `foundByName()`.

## Environment workaround (not a kit bug)

`:core` depends on `com.github.Anuken:rhino` from jitpack, which this environment
blocks (403). `scripts/build_local_deps.sh` clones Anuken's `rhino` at the pinned SHA
from GitHub and publishes it to `~/.m2` (which `build.gradle` already checks first via
`mavenLocal()`), unblocking `:core`. In a normal network with jitpack access this is
unnecessary — the standard bootstrap resolves it directly.

## The "memory ceiling" was a reflection blow-up (resolved)

The earlier conclusion that the compile inherently needs ~24-28 GB was wrong. Heap
histograms of the running compiler showed 400M+ `HashMap$Node`s created inside
`DependencyAnalyzer.processDependencies`, with the main thread in
`ReflectionDependencyListener.handleFieldSet`. Because the reflection policy made *every*
field of every `arc.*`/`mindustry.*` class reflectable, each reflective `Field.set(obj,
value)` site (Arc Json, DataPatcher) connected every type that can reach `value` to every
field: a fields x types product.

`MindustryReflectionPolicy` now keeps value-typed fields (primitives, primitive arrays,
String, boxed, enums) reflectable everywhere, and object-typed fields only in the
Json-serialized packages (`mindustry.game/io/maps/net` plus a few stack/entry types). The
dependency analysis then finishes in ~2 minutes and the whole compile in ~4 minutes inside
13 GB.

## From "compiles" to "playable" (November 2026)

Compile-time gaps (TeaVM 0.15 class library):
- `java.util.concurrent` executors/futures/ForkJoin/`LinkedBlockingQueue`/`SynchronousQueue`,
  `java.text.StringCharacterIterator` and SHA-256 `java.security.MessageDigest` are emulated
  single-threaded under `web-teavm/src/main/java/org/teavm/classlib/` (TeaVM resolves
  `java.x.Y` to `org.teavm.classlib.java.x.TY`). Tasks run synchronously; futures are done.
- `scripts/patch_web_jre.py` handles single members TeaVM lacks: `Class.isAnonymousClass`
  (-> `arc.util.WebCompat`), `Class.getResource`, `Thread.sleep(long,int)`, `sun.misc.Unsafe`.
- `arc.util.Buffers` gets a pure-Java substitution; remaining Arc JNI `native`s are given
  throwing bodies at compile time by `ArcJniStubPlugin` (a TeaVM `ClassHolderTransformer`),
  since the browser always takes Arc's pure-Java paths.

Runtime fixes found by booting in Chromium:
- GL bridge: `null` pixel/data buffers (FrameBuffer textures) and `Uint8Array`/`Uint16Array`
  views for texture uploads (WebGL rejects TeaVM's default `Int8Array`).
- `Mesh` uses VBOs on WebGL (WebGL has no client-side vertex arrays).
- Arc extension classpath assets (`fx` vfxshaders) are staged into the asset pack.
- `Version` reads `version.properties` through `Core.files` on web.
- The game loop runs on a TeaVM green thread that `@Async`-waits for
  `requestAnimationFrame`, so `Thread.yield` (Arc `AssetManager`) and friends work.
- Fatal errors are shown on the page, not only in the console.

See `PORT_STATUS.md` for the verified gameplay gates and what is still open.
