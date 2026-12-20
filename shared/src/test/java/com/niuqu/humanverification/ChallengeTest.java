package com.niuqu.humanverification;

import static org.junit.jupiter.api.Assertions.*;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class ChallengeTest {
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

    @Test void serviceSplitPreservesLegacyServiceSelection() {
        var rng=RandomGenerator.of("Xoroshiro128PlusPlus");
        var draws=new Challenge.Draws();
        for(int i=0;i<100;i++) {
            int grid=draws.draw(1,rng), slider=draws.draw(5,rng);
            assertTrue(grid==1 || grid>=Challenge.LIGHTS);
            assertTrue(slider==5 || slider>=Challenge.COOKIE);
        }
        assertEquals(1,Challenge.service(Challenge.LIGHTS));
        assertEquals(5,Challenge.service(Challenge.COOKIE));
        assertEquals(0,Challenge.service(Challenge.TROLL));
    }

    @Test void everySlotOfTheLiveDrawIsAccountedFor() {
        var draws=new Challenge.Draws();
        int[] counts=new int[32];
        for(int i=0;i<20;i++){
            final int slot=i;
            counts[draws.draw(0,new java.util.Random(){
                public int nextInt(int n){assertEquals(20,n);return slot;}
            })]++;
        }
        assertEquals(18,counts[0]);assertEquals(1,counts[13]);assertEquals(1,counts[14]);
        for(int service:new int[]{1,4,5}){
            int[] pool=switch(service){case 1->new int[]{15,16,17,18,21,24,25,27,29,30};case 4->new int[]{19,20,26};default->new int[]{22,23,28,31};};
            int[] actual=new int[32],expected=new int[32];
            for(int cycle=0;cycle<8;cycle++){
                var seen=new java.util.HashSet<Integer>();
                for(int j=0;j<pool.length;j++){
                    final int slot=cycle;
                    for(int k=0;k<4;k++)actual[draws.draw(service,new java.util.Random(){
                        public int nextInt(int n){assertEquals(8,n);return slot;}
                    })]++;
                    int id=draws.draw(service,new java.util.Random(cycle));
                    assertTrue(seen.add(id));assertEquals(service,Challenge.service(id));actual[id]++;
                }
            }
            expected[service]=(service==4?32:20)*pool.length;
            if(service!=4)for(int i=0;i<3;i++)expected[(service==1?7:10)+i]=4*pool.length;
            for(int id:pool)expected[id]=8;
            assertArrayEquals(expected,actual);
        }
    }
    @Test void mixedServicesShareCadence(){
        var draws=new Challenge.Draws();var rng=new java.util.Random(31);
        for(int i=1;i<=500;i++){
            for(int other:new int[]{0,2,3,6})assertEquals(other,Challenge.service(draws.draw(other,rng)));
            int service=new int[]{1,4,5}[rng.nextInt(3)];int id=draws.draw(service,rng);
            assertEquals(service,Challenge.service(id));assertEquals(i%5==0,id>=15);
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
