package com.niuqu.humanverification;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;

/** Measure a whole region before painting. Sibling paragraphs share one type scale. */
final class TextFlow {
    record Line(String text,float center) {}
    record Block(List<Line> lines,float size,float height) {}
    static Block fit(List<String> paragraphs,int width,int height,int size,int gap,ToDoubleBiFunction<String,Integer> measure){
        return fit(paragraphs,width,height,size,gap,HvTokens.TYPE_LINE,measure);
    }
    static Block fit(List<String> paragraphs,int width,int height,int size,int gap,int lineHeight,ToDoubleBiFunction<String,Integer> measure){
        // A last resort for bounded cards: reflow the entire group at a smaller size.
        for(int pt=size;pt>0;pt--){
            int measuredSize=pt;
            var lines=new ArrayList<Line>();
            float leading=(float)Math.ceil(pt*lineHeight/(double)HvTokens.TYPE_SIZE);
            float y=0;
            for(String paragraph:paragraphs){
                if(!lines.isEmpty())y+=gap;
                for(String part:paragraph.split("\n",-1)){
                    for(String line:wrap(part,width,s->measure.applyAsDouble(s,measuredSize))){
                        lines.add(new Line(line,y+leading/2));y+=leading;
                    }
                }
            }
            if(y<=height)return new Block(List.copyOf(lines),pt,y);
        }
        throw new IllegalArgumentException("Text region has no room for its paragraphs");
    }
    private static List<String> wrap(String s,double max,ToDoubleFunction<String> measure){
        if(measure.applyAsDouble(s)<=max)return List.of(s);
        var breaks=BreakIterator.getLineInstance(Locale.ROOT);breaks.setText(s);
        var out=new ArrayList<String>();
        for(int start=0;start<s.length();){
            int end=start;
            for(int n=breaks.following(start);n!=BreakIterator.DONE;n=breaks.next()){
                if(measure.applyAsDouble(s.substring(start,n).stripTrailing())>max)break;
                end=n;
            }
            if(end==start){
                var chars=BreakIterator.getCharacterInstance(Locale.ROOT);chars.setText(s);
                end=chars.following(start);
                for(int n=chars.next();n!=BreakIterator.DONE;n=chars.next()){
                    if(measure.applyAsDouble(s.substring(start,n))>max)break;
                    end=n;
                }
            }
            out.add(s.substring(start,end).stripTrailing());start=end;
            while(start<s.length()&&Character.isWhitespace(s.charAt(start)))start++;
        }
        return out;
    }
}
