package org.teavm.classlib.java.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.TimeUnit;

public class TFutureTask<V> implements RunnableFuture<V>{
    private Callable<V> callable;
    private boolean done, cancelled;
    private V result;
    private Throwable failure;

    public TFutureTask(Callable<V> callable){
        if(callable == null) throw new NullPointerException();
        this.callable = callable;
    }

    public TFutureTask(Runnable runnable, V result){
        if(runnable == null) throw new NullPointerException();
        this.callable = () -> { runnable.run(); return result; };
    }

    @Override public void run(){
        if(done) return;
        Callable<V> c = callable;
        callable = null;
        try{
            set(c.call());
        }catch(Throwable t){
            setException(t);
        }
    }

    protected void set(V v){
        if(done) return;
        result = v;
        done = true;
        done();
    }

    protected void setException(Throwable t){
        if(done) return;
        failure = t;
        done = true;
        done();
    }

    protected void done(){}

    @Override public boolean cancel(boolean mayInterruptIfRunning){
        if(done) return false;
        cancelled = done = true;
        callable = null;
        done();
        return true;
    }

    @Override public boolean isCancelled(){ return cancelled; }
    @Override public boolean isDone(){ return done; }

    @Override public V get() throws InterruptedException, ExecutionException{
        // Single-threaded: a task that has not run yet can never be completed by another thread,
        // so run it now instead of deadlocking.
        if(!done) run();
        if(cancelled) throw new CancellationException();
        if(failure != null) throw new ExecutionException(failure);
        return result;
    }

    @Override public V get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException{
        return get();
    }
}
