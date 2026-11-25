#!/usr/bin/env python3
"""Source patches for JRE members TeaVM 0.15 cannot provide through class-library emulation.

Whole JRE *classes* that TeaVM lacks (java.util.concurrent executors/futures/ForkJoin,
LinkedBlockingQueue, java.text.StringCharacterIterator, java.security.MessageDigest) are
emulated in web-teavm under org.teavm.classlib.java.* and need no source change. What is
left here are single *members* of classes TeaVM already implements (adding one would mean
replacing TeaVM's whole java.lang.Class/Thread), plus the JVM-internal sun.misc.Unsafe:

  * Class.isAnonymousClass()          -> arc.util.WebCompat.isAnonymous(cls)
  * Class.getResource(String)         -> getResourceAsStream(String) probe in Fi.exists
  * Thread.sleep(long, int)           -> Thread.sleep(long) in Threads.sleep
  * sun.misc.Unsafe (UnsafeBuffers)   -> pure-Java ByteBuffer copy in Pixmap.copyMem

Every rewrite is behaviour-preserving on the JVM too, because the patched Arc is shared with
the desktop build and Mindustry's own :tools:pack sprite generator.

usage: patch_web_jre.py <Arc checkout> <Mindustry checkout>
"""
from pathlib import Path
import re
import sys

if len(sys.argv) != 3:
    raise SystemExit(__doc__)

arc = Path(sys.argv[1]).resolve()
mindustry = Path(sys.argv[2]).resolve()


def replace_once(path: Path, old: str, new: str, label: str):
    text = path.read_text(encoding="utf-8")
    if (new and new in text) or (not new and old not in text):
        print(f"already patched: {label}")
        return
    if text.count(old) != 1:
        raise SystemExit(f"patch anchor for '{label}' found {text.count(old)}x in {path} (expected 1)")
    path.write_text(text.replace(old, new), encoding="utf-8")
    print(f"patched: {label}")


# --- arc.util.WebCompat: helper used by the isAnonymousClass rewrite -------------------------
webcompat = arc / "arc-core/src/arc/util/WebCompat.java"
webcompat.write_text('''package arc.util;

/** Portable replacements for JRE reflection members that browser (TeaVM) targets lack. */
public final class WebCompat{
    private WebCompat(){}

    /**
     * Equivalent of {@link Class#isAnonymousClass()} based on the binary name: javac names
     * anonymous classes {@code Outer$<number>}. Local classes ({@code Outer$1Local}) and
     * lambdas are not anonymous, matching the JVM.
     */
    public static boolean isAnonymous(Class<?> type){
        if(type == null || type.isArray() || type.isPrimitive()) return false;
        String name = type.getName();
        int i = name.lastIndexOf('$');
        if(i < 0 || i == name.length() - 1) return false;
        for(int j = i + 1; j < name.length(); j++){
            char c = name.charAt(j);
            if(c < '0' || c > '9') return false;
        }
        return true;
    }
}
''', encoding="utf-8")
print("wrote arc.util.WebCompat")

# --- Class.isAnonymousClass() everywhere in Arc + Mindustry sources --------------------------
anon = re.compile(r"\b([A-Za-z_]\w*(?:\.getClass\(\))?)\.isAnonymousClass\(\)")
roots = [arc / "arc-core/src", arc / "extensions", mindustry / "core/src"]
count = 0
for root in roots:
    if not root.exists():
        continue
    for path in root.rglob("*.java"):
        if path == webcompat:
            continue
        text = path.read_text(encoding="utf-8")
        if ".isAnonymousClass()" not in text:
            continue
        new, n = anon.subn(r"arc.util.WebCompat.isAnonymous(\1)", text)
        if ".isAnonymousClass()" in new:
            raise SystemExit(f"unhandled isAnonymousClass() receiver in {path}")
        path.write_text(new, encoding="utf-8")
        count += n
print(f"patched: {count} Class.isAnonymousClass() call sites -> WebCompat.isAnonymous")

# --- Fi.exists: Class.getResource is absent; probe with getResourceAsStream ------------------
replace_once(
    arc / "arc-core/src/arc/files/Fi.java",
    "                return Fi.class.getResource(\"/\" + file.getPath().replace('\\\\', '/')) != null;",
    "                return classpathResourceExists(\"/\" + file.getPath().replace('\\\\', '/'));",
    "Fi.exists classpath probe without Class.getResource",
)
replace_once(
    arc / "arc-core/src/arc/files/Fi.java",
    "    public boolean exists(){\n        switch(type){",
    "    private static boolean classpathResourceExists(String path){\n"
    "        InputStream input = Fi.class.getResourceAsStream(path);\n"
    "        if(input == null) return false;\n"
    "        try{ input.close(); }catch(IOException ignored){}\n"
    "        return true;\n"
    "    }\n\n"
    "    public boolean exists(){\n        switch(type){",
    "Fi.classpathResourceExists helper",
)

# --- Threads.sleep(long, int): TeaVM only has Thread.sleep(long) -----------------------------
replace_once(
    arc / "arc-core/src/arc/util/Threads.java",
    "            Thread.sleep(ms, ns);",
    "            Thread.sleep(ns >= 500_000 ? ms + 1 : ms);",
    "Threads.sleep(ms, ns) without Thread.sleep(long, int)",
)

# --- Pixmap: drop sun.misc.Unsafe (UnsafeBuffers); copy with plain ByteBuffer access ---------
pixmap = arc / "arc-core/src/arc/graphics/Pixmap.java"
replace_once(
    pixmap,
    "        if(!supportsBufferCopy && !OS.isIos){\n            UnsafeBuffers.checkInit();\n        }\n",
    "",
    "Pixmap no longer initialises sun.misc.Unsafe",
)
replace_once(
    pixmap,
    "            if(!OS.isIos && !UnsafeBuffers.failed){\n"
    "                UnsafeBuffers.copy(src, srcOffset, dst, dstOffset, len);\n"
    "            }else{\n"
    "                Buffers.copyJni(src, srcOffset, dst, dstOffset, len);\n"
    "            }",
    "            //portable fallback: no sun.misc.Unsafe and no JNI (works on every backend)\n"
    "            for(int i = 0; i < len; i++){\n"
    "                dst.put(dstOffset + i, src.get(srcOffset + i));\n"
    "            }",
    "Pixmap.copyMem pure-Java fallback",
)

# --- Mesh: WebGL has no client-side vertex arrays; always use VBOs on the web -----------------
replace_once(
    arc / "arc-core/src/arc/graphics/Mesh.java",
    "        if(useVertexArray && Core.gl30 == null){",
    "        if(useVertexArray && Core.gl30 == null && !(Core.app != null && Core.app.isWeb())){",
    "Mesh uses VBOs (not client vertex arrays) on WebGL",
)

# --- Version: desktop reads version.properties through a JVM classpath fallback ---------------
replace_once(
    mindustry / "core/src/mindustry/core/Version.java",
    "        Fi file = OS.isAndroid || OS.isIos ? Core.files.internal(\"version.properties\") : new Fi(\"version.properties\", FileType.internal);",
    "        Fi file = OS.isAndroid || OS.isIos || (Core.app != null && Core.app.isWeb()) ? Core.files.internal(\"version.properties\") : new Fi(\"version.properties\", FileType.internal);",
    "Version reads version.properties through Core.files on web",
)
