package org.teavm.classlib.java.util.concurrent;

import java.util.AbstractQueue;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Iterator;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/** Unsynchronised queue: with one thread there is never a producer to wait for. */
public class TLinkedBlockingQueue<E> extends AbstractQueue<E> implements BlockingQueue<E>{
    private final ArrayDeque<E> items = new ArrayDeque<>();
    private final int capacity;

    public TLinkedBlockingQueue(){ this(Integer.MAX_VALUE); }
    public TLinkedBlockingQueue(int capacity){
        if(capacity <= 0) throw new IllegalArgumentException();
        this.capacity = capacity;
    }
    public TLinkedBlockingQueue(Collection<? extends E> c){
        this(Integer.MAX_VALUE);
        addAll(c);
    }

    @Override public boolean offer(E e){
        if(e == null) throw new NullPointerException();
        if(items.size() >= capacity) return false;
        items.addLast(e);
        return true;
    }
    @Override public boolean offer(E e, long timeout, TimeUnit unit){ return offer(e); }
    @Override public void put(E e){
        if(!offer(e)) throw new IllegalStateException("Queue full (cannot block on the browser thread)");
    }
    @Override public E take(){
        E e = items.pollFirst();
        if(e == null) throw new IllegalStateException("Queue empty (cannot block on the browser thread)");
        return e;
    }
    @Override public E poll(long timeout, TimeUnit unit){ return items.pollFirst(); }
    @Override public E poll(){ return items.pollFirst(); }
    @Override public E peek(){ return items.peekFirst(); }
    @Override public int size(){ return items.size(); }
    @Override public int remainingCapacity(){ return capacity == Integer.MAX_VALUE ? Integer.MAX_VALUE : capacity - items.size(); }
    @Override public Iterator<E> iterator(){ return items.iterator(); }
    @Override public void clear(){ items.clear(); }
    @Override public int drainTo(Collection<? super E> c){ return drainTo(c, Integer.MAX_VALUE); }
    @Override public int drainTo(Collection<? super E> c, int maxElements){
        int n = 0;
        while(n < maxElements && !items.isEmpty()){
            c.add(items.pollFirst());
            n++;
        }
        return n;
    }
}
