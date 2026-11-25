package org.teavm.classlib.java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.TimeUnit;

public abstract class TAbstractExecutorService implements ExecutorService{
    protected <T> RunnableFuture<T> newTaskFor(Runnable runnable, T value){ return new FutureTask<>(runnable, value); }
    protected <T> RunnableFuture<T> newTaskFor(Callable<T> callable){ return new FutureTask<>(callable); }

    @Override public Future<?> submit(Runnable task){
        RunnableFuture<Void> f = newTaskFor(task, null);
        execute(f);
        return f;
    }

    @Override public <T> Future<T> submit(Runnable task, T result){
        RunnableFuture<T> f = newTaskFor(task, result);
        execute(f);
        return f;
    }

    @Override public <T> Future<T> submit(Callable<T> task){
        RunnableFuture<T> f = newTaskFor(task);
        execute(f);
        return f;
    }

    @Override public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks){
        List<Future<T>> out = new ArrayList<>(tasks.size());
        for(Callable<T> c : tasks){
            RunnableFuture<T> f = newTaskFor(c);
            out.add(f);
            f.run();
        }
        return out;
    }

    @Override public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit){
        return invokeAll(tasks);
    }

    @Override public <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException{
        ExecutionException last = null;
        for(Callable<T> c : tasks){
            try{
                return c.call();
            }catch(Throwable t){
                last = new ExecutionException(t);
            }
        }
        if(last == null) throw new IllegalArgumentException("no tasks");
        throw last;
    }

    @Override public <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws ExecutionException{
        return invokeAny(tasks);
    }
}
