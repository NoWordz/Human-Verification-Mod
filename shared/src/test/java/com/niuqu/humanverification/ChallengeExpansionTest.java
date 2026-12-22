package com.niuqu.humanverification;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ChallengeExpansionTest {
 @Test void numberCardsAreStackLimits(){
  for(int seed=0;seed<128;seed++){
   var q=new Challenge(Challenge.NUMBERS,new Random(seed));
   var small=Set.of("ender_pearl","snowball","egg","bucket");
   var normal=Set.of("diamond","emerald","apple","iron_ingot","stick","carrot");
   assertTrue(small.contains(q.labels[0])&&normal.contains(q.labels[1])||normal.contains(q.labels[0])&&small.contains(q.labels[1]));
   assertEquals(Set.of("water_bucket","iron_pickaxe","bow","shears"),Set.of(q.labels[2],q.labels[3],q.labels[4],q.labels[5]));
   q.select(0);q.select(1);assertTrue(q.correct());q.undo();assertFalse(q.correct());
  }
 }
 @Test void oreCardsPairWithMatchingDrops(){
  var q=new Puzzle(24,new Random(8),0);
  for(int type=0;type<3;type++){
   int a=q.cells.indexOf(type),b=q.cells.lastIndexOf(type);
   assertNotEquals(a,b);q.select(a,0);q.select(b,0);
   assertTrue(q.matched.contains(a)&&q.matched.contains(b));
  }
  assertTrue(q.correct());
 }
}
