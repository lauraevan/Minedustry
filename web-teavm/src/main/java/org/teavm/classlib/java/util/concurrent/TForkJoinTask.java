package org.teavm.classlib.java.util.concurrent;

import java.util.Collection;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** ForkJoin task whose fork() computes in place on the single browser thread. */
public abstract class TForkJoinTask<V> implements Future<V>{
    private boolean done, cancelled;
    private Throwable failure;

    public abstract V getRawResult();
    protected abstract void setRawResult(V value);
    protected abstract boolean exec();

    final void doExec(){
        if(done) return;
        try{
            exec();
        }catch(Throwable t){
            failure = t;
        }
        done = true;
    }

    private void rethrow(){
        if(cancelled) throw new CancellationException();
        if(failure instanceof RuntimeException) throw (RuntimeException)failure;
        if(failure instanceof Error) throw (Error)failure;
        if(failure != null) throw new RuntimeException(failure);
    }

    public final ForkJoinTask<V> fork(){
        doExec();
        @SuppressWarnings("unchecked") ForkJoinTask<V> self = (ForkJoinTask<V>)(Object)this;
        return self;
    }

    public final V join(){
        doExec();
        rethrow();
        return getRawResult();
    }

    public final V invoke(){ return join(); }

    public static void invokeAll(ForkJoinTask<?> t1, ForkJoinTask<?> t2){
        t1.invoke();
        t2.invoke();
    }

    public static void invokeAll(ForkJoinTask<?>... tasks){
        for(ForkJoinTask<?> t : tasks) t.invoke();
    }

    public static <T extends ForkJoinTask<?>> Collection<T> invokeAll(Collection<T> tasks){
        for(T t : tasks) t.invoke();
        return tasks;
    }

    @Override public boolean cancel(boolean mayInterruptIfRunning){
        if(done) return false;
        cancelled = done = true;
        return true;
    }
    @Override public final boolean isDone(){ return done; }
    @Override public final boolean isCancelled(){ return cancelled; }
    public final boolean isCompletedAbnormally(){ return cancelled || failure != null; }
    public final boolean isCompletedNormally(){ return done && !cancelled && failure == null; }
    public final Throwable getException(){ return cancelled ? new CancellationException() : failure; }
    public void reinitialize(){ done = cancelled = false; failure = null; }

    @Override public final V get() throws ExecutionException{
        doExec();
        if(cancelled) throw new CancellationException();
        if(failure != null) throw new ExecutionException(failure);
        return getRawResult();
    }

    @Override public final V get(long timeout, TimeUnit unit) throws ExecutionException{ return get(); }

    public static <T> ForkJoinTask<T> adapt(Runnable runnable, T result){
        return new java.util.concurrent.RecursiveTask<T>(){
            @Override protected T compute(){ runnable.run(); return result; }
        };
    }

    public static ForkJoinTask<?> adapt(Runnable runnable){ return adapt(runnable, null); }

    public static <T> ForkJoinTask<T> adapt(java.util.concurrent.Callable<? extends T> callable){
        return new java.util.concurrent.RecursiveTask<T>(){
            @Override protected T compute(){
                try{
                    return callable.call();
                }catch(RuntimeException e){
                    throw e;
                }catch(Exception e){
                    throw new RuntimeException(e);
                }
            }
        };
    }
}
