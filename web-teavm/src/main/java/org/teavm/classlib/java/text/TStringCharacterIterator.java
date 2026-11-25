package org.teavm.classlib.java.text;

import java.text.CharacterIterator;

/** java.text.StringCharacterIterator, absent from TeaVM 0.15's class library. */
public final class TStringCharacterIterator implements CharacterIterator{
    private String text;
    private int begin, end, pos;

    public TStringCharacterIterator(String text){ this(text, 0); }
    public TStringCharacterIterator(String text, int pos){ this(text, 0, text.length(), pos); }
    public TStringCharacterIterator(String text, int begin, int end, int pos){
        if(text == null) throw new NullPointerException();
        if(begin < 0 || begin > end || end > text.length() || pos < begin || pos > end) throw new IllegalArgumentException();
        this.text = text;
        this.begin = begin;
        this.end = end;
        this.pos = pos;
    }

    public void setText(String text){
        if(text == null) throw new NullPointerException();
        this.text = text;
        begin = pos = 0;
        end = text.length();
    }

    @Override public char first(){ pos = begin; return current(); }
    @Override public char last(){ pos = end > begin ? end - 1 : end; return current(); }
    @Override public char setIndex(int p){
        if(p < begin || p > end) throw new IllegalArgumentException("Invalid index");
        pos = p;
        return current();
    }
    @Override public char current(){ return pos >= begin && pos < end ? text.charAt(pos) : DONE; }
    @Override public char next(){
        if(pos < end - 1){ pos++; return text.charAt(pos); }
        pos = end;
        return DONE;
    }
    @Override public char previous(){
        if(pos > begin){ pos--; return text.charAt(pos); }
        return DONE;
    }
    @Override public int getBeginIndex(){ return begin; }
    @Override public int getEndIndex(){ return end; }
    @Override public int getIndex(){ return pos; }
    @Override public Object clone(){ return new TStringCharacterIterator(text, begin, end, pos); }
}
