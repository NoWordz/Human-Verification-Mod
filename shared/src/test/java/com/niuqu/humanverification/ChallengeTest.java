package com.niuqu.humanverification;

import static org.junit.jupiter.api.Assertions.*;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class ChallengeTest {
    @Test void providerStyleAndPracticeMembership(){
        int[][] groups={
            {0,1,2,3,7,13,15,25,29,34,35,36,37,43,44,45,46,50,51,53,59,62},
            {4,18,20,21,24,26,38,39,40,41,52,55,56,58,61,63,64,65,67},
            {5,8,9,10,11,12,16,17,19,22,23,27,28,30,31,32,33,42,47,48,54,57,60,66,68,69,70},
            {6,14,49}
        };
        var seen=new java.util.HashSet<Integer>();
        for(int b=0;b<groups.length;b++){
            var entries=Practice.entries(b);
            for(int k:groups[b]){
                assertTrue(seen.add(k));assertEquals(b,TrustBook.brand(k),"kind "+k);
                assertEquals(k==35?3:k==15||k==27?2:1,entries.stream().filter(e->e.kind()==k).count());
            }
        }
        assertEquals(Challenge.COUNT,seen.size());
        assertEquals(5,Challenge.service(16));
        for(int k:new int[]{35,37,53})assertEquals(1,Challenge.service(k));
        for(int k:new int[]{58,64,65})assertEquals(4,Challenge.service(k));
    }
    @Test void accessChecksExhaustTheirOwnPoolBeforeRepeating(){
        var draws=new Challenge.Draws();var random=new java.util.Random(42);
        int[] last=new int[3];
        for(int i=0;i<12;i++){
            int k=draws.draw(3,9,random);
            if(i>=3)assertEquals(last[i%3],k);
            last[i%3]=k;
        }
        assertEquals(java.util.Set.of(6,14,49),java.util.Set.of(last[0],last[1],last[2]));
    }
    @Test void caveAndFuelSetsRequireEveryTargetAndNothingElse(){
        var r=new java.util.Random(72);
        var counts=new java.util.HashSet<Integer>();
        boolean numbers=false;
        for(int n=0;n<160;n++){
            var q=new Puzzle(15,r,0);
            int wrong=-1;
            for(int i=0;i<9;i++){
                int v=q.cells.get(i);
                boolean ore=q.theme==Puzzle.Theme.CAVE;
                boolean match=ore?q.rocks.get(v).base().endsWith("diamond_ore"):java.util.Set.of("coal","charcoal","stick","blaze_rod").contains(Puzzle.MATERIALS.get(v));
                if(match)q.select(i,0);else wrong=i;
            }
            if(q.theme==Puzzle.Theme.CAVE)counts.add(q.picks.size());
            else {numbers=true;assertEquals(4,q.picks.size());}
            assertTrue(q.correct());
            q.select(wrong,0);assertFalse(q.correct());
            q.select(wrong,0);assertTrue(q.correct());
            q.select(q.picks.getFirst(),0);assertFalse(q.correct());
            q.reset(1);assertTrue(q.picks.isEmpty());assertFalse(q.correct());assertEquals(q.initial,q.cells);
        }
        assertTrue(numbers);assertEquals(java.util.Set.of(2,3,4,5),counts);
    }
    @Test void copperAndMoonRequireAscendingStages(){
        var r=new java.util.Random(45);
        var themes=new java.util.HashSet<Puzzle.Theme>();
        for(int n=0;n<40;n++){
            var q=new Puzzle(27,r,0);themes.add(q.theme);
            for(int v=3;v>=0;v--)q.select(q.cells.indexOf(v),0);
            assertFalse(q.correct());q.reset(1);
            for(int v=0;v<4;v++)q.select(q.cells.indexOf(v),1);
            assertTrue(q.correct());
        }
        assertEquals(java.util.Set.of(Puzzle.Theme.CLASSIC,Puzzle.Theme.COPPER),themes);
    }
    @Test void newVariantsKeepTheirExpectedAnswers() {
        var rng=RandomGenerator.getDefault();
        var words=new Challenge(Challenge.WORDS,rng);
        words.select(0);words.select(1);words.select(2);
        assertTrue(words.correct());
        words.undo();words.select(4);
        assertFalse(words.correct());

        var numbers=new Challenge(Challenge.NUMBERS,rng);
        numbers.select(0);numbers.select(1);
        assertTrue(numbers.correct());
        var copper=new Challenge(Challenge.COPPER,rng);
        copper.placed=2;
        assertTrue(copper.correct());
        copper.placed=1;
        assertFalse(copper.correct());
    }

    @Test void allProvidersCanReachExactlyTheirOwnChallenges(){
        var rng=new java.util.Random(14);var draws=new Challenge.Draws();
        for(int brand=0;brand<4;brand++){
            var seen=new java.util.HashSet<Integer>();
            for(int i=0;i<5000;i++){
                int k=draws.draw(brand,4+i%6,rng);
                assertEquals(brand,TrustBook.brand(k));seen.add(k);
            }
            for(int k=0;k<Challenge.COUNT;k++)assertEquals(brand==TrustBook.brand(k),seen.contains(k));
        }
    }
    @Test void entryAndGameplayHaveSeparatePools(){
        var draws=new Challenge.Draws();var rng=new java.util.Random(37);
        var history=new java.util.ArrayDeque<Integer>();
        for(int i=0;i<500;i++){
            assertEquals(0,draws.draw(0,i%4,rng));
            int k=draws.draw(i%3,4+i%6,rng);
            assertFalse(history.contains(k));history.add(k);if(history.size()>5)history.remove();
        }
        for(int i=0;i<5;i++){
            int slot=i;
            assertEquals(i==0?14:6,draws.draw(3,0,new java.util.Random(){public int nextInt(int n){return slot;}}));
        }
    }
    @Test void everyMazeHasAnInteriorDeadEnd(){
        assertFalse(Puzzle.MAZES.isEmpty());
        for(var layout:Puzzle.MAZES){
            var route=layout.route();assertEquals(0,route.getFirst());assertEquals(24,route.getLast());
            assertFalse(route.contains(layout.leaf()));
            var cells=new java.util.HashSet<>(route);cells.add(layout.leaf());
            int forks=0;
            for(int i:cells){
                long degree=cells.stream().filter(j->Math.abs(i%5-j%5)+Math.abs(i/5-j/5)==1).count();
                if(i==0||i==24||i==layout.leaf())assertEquals(1,degree);
                else if(degree==3)forks++;else assertEquals(2,degree);
            }
            assertEquals(1,forks);
        }
    }
    @Test void minecraftMemePuzzlesKeepVariableAnswers(){
        var random=new java.util.Random(4);
        for(int seed=0;seed<80;seed++){
            var road=new Puzzle(17,random,0);
            road.select(0,0);assertTrue(road.picks.isEmpty());
            for(int row=2;row>=0;row--){
                long time=(2-row)*2200L;
                for(int i=row*3;i<row*3+3;i++)if(!road.red(i,time)&&!road.occupied(i)){road.select(i,time);break;}
            }
            assertTrue(road.correct());road.reset(0);
            road.select(6+(road.a+2)%3,0);assertTrue(road.picks.isEmpty());
            var chest=new Puzzle(18,random,0);
            assertEquals(9,new java.util.HashSet<>(chest.cells).size());
            chest.select(chest.goal,3999);assertFalse(chest.correct());
            chest.select((chest.goal+1)%9,4000);assertFalse(chest.correct());
            chest.select(chest.goal,4001);assertTrue(chest.correct());
            var village=new Puzzle(19,random,0);
            village.select(8,0);assertFalse(village.correct());
            village.path.forEach(i->village.select(i,0));assertTrue(village.rang&&village.correct());
            var house=new Puzzle(23,random,0);
            assertFalse(house.correct());
            for(int i=0;i<4;i++)if(house.cells.get(i)!=i){house.select(i,0);house.select(house.cells.indexOf(i),0);}
            assertTrue(house.correct());house.reset(0);assertFalse(house.correct());
        }
    }
    @Test void labelLogoPaddingAndGapAreNotControls() {
        for(int y=205;y<295;y++)for(int x=0;x<360;x++){
            assertEquals(x>=20&&x<=51&&y>=234&&y<=265,Hit.CHECK.has(x,y));
            int link=Hit.link(x,y);
            if(y<268||y>=288||x<230||x>=350||x>=284&&x<296)assertEquals(0,link);
            else assertEquals(x<290?1:2,link);
        }
        for(int x=168;x<192;x++)assertEquals(0,Hit.turn(x,380));
        assertEquals(-1,Hit.turn(100,380));assertEquals(1,Hit.turn(250,380));
        assertFalse(Hit.SEND.has(347,465));
    }
    @Test void repeatedAndCombinedDigitsDoNotCountAsTwo() {
        var q=new Challenge(Challenge.NUMBERS,new java.util.Random(2));
        q.select(2);assertFalse(q.correct());q.clear();
        q.select(0);q.select(0);assertEquals(1,q.order.size());q.select(1);assertTrue(q.correct());
        for(int kind:new int[]{Challenge.CAT,Challenge.COOKIE}){
            var drag=new Challenge(kind,new java.util.Random(8));
            assertFalse(drag.correct());drag.placed=0;assertTrue(drag.correct());
            drag.clear();assertFalse(drag.correct());
        }
    }
}
