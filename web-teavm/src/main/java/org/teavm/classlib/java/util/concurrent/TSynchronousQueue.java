package org.teavm.classlib.java.util.concurrent;

import java.util.AbstractQueue;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A hand-off queue with no capacity. With a single thread no consumer can ever be waiting,
 * so offers fail and polls find nothing; the emulated ThreadPoolExecutor never queues work.
 */
public class TSynchronousQueue<E> extends AbstractQueue<E> implements BlockingQueue<E>{
    public TSynchronousQueue(){}
    public TSynchronousQueue(boolean fair){}

    @Override public boolean offer(E e){ if(e == null) throw new NullPointerException(); return false; }
    @Override public boolean offer(E e, long timeout, TimeUnit unit){ return offer(e); }
    @Override public void put(E e){ throw new IllegalStateException("SynchronousQueue hand-off cannot block on the browser thread"); }
    @Override public E take(){ throw new IllegalStateException("SynchronousQueue hand-off cannot block on the browser thread"); }
    @Override public E poll(long timeout, TimeUnit unit){ return null; }
    @Override public E poll(){ return null; }
    @Override public E peek(){ return null; }
    @Override public int size(){ return 0; }
    @Override public int remainingCapacity(){ return 0; }
    @Override public Iterator<E> iterator(){ return Collections.emptyIterator(); }
    @Override public int drainTo(Collection<? super E> c){ return 0; }
    @Override public int drainTo(Collection<? super E> c, int maxElements){ return 0; }
}
