package org.teavm.classlib.java.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public final class TExecutors{
    private TExecutors(){}

    private static ExecutorService pool(int threads){
        return new ThreadPoolExecutor(threads, threads, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    }

    public static ExecutorService newFixedThreadPool(int nThreads){ return pool(nThreads); }
    public static ExecutorService newFixedThreadPool(int nThreads, ThreadFactory factory){ return pool(nThreads); }
    public static ExecutorService newCachedThreadPool(){ return pool(1); }
    public static ExecutorService newCachedThreadPool(ThreadFactory factory){ return pool(1); }
    public static ExecutorService newSingleThreadExecutor(){ return pool(1); }
    public static ExecutorService newSingleThreadExecutor(ThreadFactory factory){ return pool(1); }
    public static ExecutorService newWorkStealingPool(){ return pool(1); }
    public static ExecutorService newWorkStealingPool(int parallelism){ return pool(1); }

    public static <T> Callable<T> callable(Runnable task, T result){
        if(task == null) throw new NullPointerException();
        return () -> { task.run(); return result; };
    }

    public static Callable<Object> callable(Runnable task){ return callable(task, null); }
}
