package com.niuqu.humanverification;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TextFlowTest {
    @Test void paragraphsKeepSpacingAndWordsAtOneSize(){
        var b=TextFlow.fit(List.of("one two three","next"),80,110,16,10,(s,pt)->s.length()*pt/2.0);
        assertEquals(List.of("one two","three","next"),b.lines().stream().map(TextFlow.Line::text).toList());
        assertEquals(16,b.size());assertEquals(76,b.height());
        assertEquals(32,b.lines().get(2).center()-b.lines().get(1).center());
    }
    @Test void constrainedRegionReflowsMixedTextWithoutLosingCharacters(){
        String copy="档案：Minecraft验证完成。";
        var b=TextFlow.fit(List.of(copy),60,64,18,10,(s,pt)->s.codePointCount(0,s.length())*pt);
        assertTrue(b.height()<=64);assertTrue(b.size()<18);
        assertEquals(copy,String.join("",b.lines().stream().map(TextFlow.Line::text).toList()));
        for(var line:b.lines())assertTrue(line.text().length()*b.size()<=60);
    }
}
