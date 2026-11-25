/**
 * Single-threaded browser emulation of the java.util.concurrent types TeaVM 0.15's class
 * library lacks. TeaVM resolves {@code java.util.concurrent.X} to
 * {@code org.teavm.classlib.java.util.concurrent.TX} on the compile classpath, so these
 * classes stand in for the JRE ones without patching any Arc/Mindustry call site.
 *
 * <p>Semantics: a browser page has one thread. Executors run each task synchronously inside
 * {@code execute}/{@code submit}, so every returned {@code Future} is already done and
 * {@code get()} never blocks. ForkJoin {@code fork()} computes in place. This preserves the
 * results callers observe (asset loading, SpriteBatch sorting, physics/pathfinding futures);
 * only the parallelism is lost.
 */
package org.teavm.classlib.java.util.concurrent;
