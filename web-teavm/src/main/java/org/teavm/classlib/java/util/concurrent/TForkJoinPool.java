package org.teavm.classlib.java.util.concurrent;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.TimeUnit;

public class TForkJoinPool extends AbstractExecutorService{
    private static ForkJoinPool common;
    private boolean shutdown;

    public TForkJoinPool(){}
    public TForkJoinPool(int parallelism){}

    public static ForkJoinPool commonPool(){
        if(common == null) common = new ForkJoinPool();
        return common;
    }

    public static int getCommonPoolParallelism(){ return 1; }
    public int getParallelism(){ return 1; }

    public <T> T invoke(ForkJoinTask<T> task){ return task.invoke(); }
    public void execute(ForkJoinTask<?> task){ task.fork(); }
    public <T> ForkJoinTask<T> submit(ForkJoinTask<T> task){ task.fork(); return task; }

    // Same covariant return types as the JDK's ForkJoinPool: callers are compiled against
    // descriptors like submit(Runnable)Ljava/util/concurrent/ForkJoinTask;.
    @Override public ForkJoinTask<?> submit(Runnable task){ return submit(ForkJoinTask.adapt(task)); }
    @Override public <T> ForkJoinTask<T> submit(Runnable task, T result){ return submit(ForkJoinTask.adapt(task, result)); }
    @Override public <T> ForkJoinTask<T> submit(java.util.concurrent.Callable<T> task){ return submit(ForkJoinTask.adapt(task)); }

    @Override public void execute(Runnable command){
        if(command == null) throw new NullPointerException();
        command.run();
    }

    @Override public void shutdown(){ if((Object)this != (Object)common) shutdown = true; }
    @Override public List<Runnable> shutdownNow(){ shutdown(); return Collections.emptyList(); }
    @Override public boolean isShutdown(){ return shutdown; }
    @Override public boolean isTerminated(){ return shutdown; }
    @Override public boolean awaitTermination(long timeout, TimeUnit unit){ return true; }
}
