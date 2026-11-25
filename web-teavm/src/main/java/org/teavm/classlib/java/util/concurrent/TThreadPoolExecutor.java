package org.teavm.classlib.java.util.concurrent;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/** Runs every task synchronously on the caller (the browser's only thread). */
public class TThreadPoolExecutor extends AbstractExecutorService{
    private int corePoolSize, maximumPoolSize;
    private boolean shutdown;

    public TThreadPoolExecutor(int corePoolSize, int maximumPoolSize, long keepAliveTime, TimeUnit unit, BlockingQueue<Runnable> workQueue){
        this.corePoolSize = corePoolSize;
        this.maximumPoolSize = maximumPoolSize;
    }

    public TThreadPoolExecutor(int corePoolSize, int maximumPoolSize, long keepAliveTime, TimeUnit unit, BlockingQueue<Runnable> workQueue, ThreadFactory threadFactory){
        this(corePoolSize, maximumPoolSize, keepAliveTime, unit, workQueue);
    }

    @Override public void execute(Runnable command){
        if(command == null) throw new NullPointerException();
        if(shutdown) throw new RejectedExecutionException("executor has been shut down");
        try{
            command.run();
        }catch(Throwable t){
            // A pool thread would hand this to its uncaught-exception handler; keep the page alive.
            t.printStackTrace();
        }
    }

    public void allowCoreThreadTimeOut(boolean value){}
    public boolean allowsCoreThreadTimeOut(){ return false; }
    public int getCorePoolSize(){ return corePoolSize; }
    public void setCorePoolSize(int size){ corePoolSize = size; }
    public int getMaximumPoolSize(){ return maximumPoolSize; }
    public void setMaximumPoolSize(int size){ maximumPoolSize = size; }
    public int getActiveCount(){ return 0; }
    public int getPoolSize(){ return 0; }

    @Override public void shutdown(){ shutdown = true; }
    @Override public List<Runnable> shutdownNow(){ shutdown = true; return Collections.emptyList(); }
    @Override public boolean isShutdown(){ return shutdown; }
    @Override public boolean isTerminated(){ return shutdown; }
    @Override public boolean awaitTermination(long timeout, TimeUnit unit){ return shutdown; }
}
