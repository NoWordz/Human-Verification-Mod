package com.niuqu.humanverification;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Random;
import org.junit.jupiter.api.Test;
class PolicyTest {
    @Test void zeroEffectiveWeightsFallBackOnlyToEnabledGameplayBrands(){
        for(int action:new int[]{4,5}){
            p.chance[action]=100;
            p.weights[action]=new int[]{80,0,20,0};p.enabled=new int[]{0,1,0,1};
            for(int slot=0;slot<2;slot++){
                int selected=slot;
                var draw=new Random(1){@Override public int nextInt(int bound){assertEquals(2,bound);return selected;}};
                assertEquals(slot==0?1:3,p.request(action,100,draw));
            }
            p.enabled=new int[4];assertEquals(-1,p.request(action,200,rng));
        }
    }
    @Test void miningAndBuildingUseIndependentStreaksAndCancellation(){
        for(int action:new int[]{4,5}){
            p.resetSession();
            var draw=new Random(1){@Override public double nextDouble(double bound){return 7;}};
            for(int i=0;i<4;i++)assertEquals(-1,p.request(action,5000+i*200,draw));
            assertTrue(p.request(action,5800,draw)>=0);
            int other=9-action;assertEquals(-1,p.request(other,5800,draw));
            p.pending=1<<other;p.cooldown=9000;
            assertEquals(-1,p.request(other,8999,draw));assertTrue(p.request(other,9000,draw)>=0);
            p.success(9000);assertEquals(-1,p.request(other,9100,draw));
        }
    }
    final Random rng=new Random(119);
    final Policy p=new Policy();
    @Test void legacySettingsKeepTheirIndicesAndDefaultLibrarySplit(){
        Policy legacy=new Policy();
        legacy.settings=new int[]{25,7,15,80,5,90,125,3,35,0};
        p.realPercent=10;
        p.apply(legacy);
        assertEquals(30,p.realPercent);
        assertArrayEquals(new int[]{25,7,15,80,5,90,125,3,35,0},p.settings);
    }
    @Test void presetAppliesLibraryPercentIncludingEndpointsAndResetsToThirty(){
        Policy custom=new Policy();
        for(int value:new int[]{0,37,100}){
            custom.realPercent=value;
            p.apply(custom);
            assertEquals(value,p.realPercent);
            assertEquals(10,p.settings.length);
        }
        p.apply(new Policy());
        assertEquals(30,p.realPercent);
    }
    @Test void invalidLibraryPercentCannotPartiallyApplyPreset(){
        Policy invalid=new Policy();
        invalid.settings[1]=5;
        p.realPercent=72;
        for(int value:new int[]{-1,101}){
            invalid.realPercent=value;
            assertThrows(IllegalArgumentException.class,invalid::validate);
            assertThrows(IllegalArgumentException.class,()->p.apply(invalid));
            assertEquals(72,p.realPercent);
            assertEquals(0,p.settings[1]);
        }
    }
    @Test void cooldownOnlyLimitsGameplay(){
        p.settings[1]=5;
        p.chance[4]=100;
        p.success(1000);
        assertEquals(0,p.request(0,2000,rng));
        assertEquals(-1,p.request(4,300999,rng));
        assertTrue(p.request(4,301000,rng)>=0);
    }
    @Test void defaultEntryAllowsAllGameplayImmediately(){
        assertEquals(0,p.settings[1]);
        assertEquals(30,p.settings[2]);
        p.success(1000);
        for(int a=4;a<10;a++){
            p.chance[a]=100;
            assertTrue(p.request(a,1001,rng)>=0,"action "+a);
        }
    }
    @Test void disablingActiveCooldownAppliesWithoutRejoining(){
        p.settings[1]=5;
        p.chance[6]=100;
        p.success(1000);
        assertEquals(-1,p.request(6,2000,rng));
        Policy draft=new Policy();
        draft.settings[1]=0;
        draft.chance[6]=100;
        p.apply(draft);
        assertTrue(p.request(6,2001,rng)>=0);
    }
    @Test void cancellationAndProtection(){
        p.pending=1<<4;
        p.protection=30000;
        assertEquals(-1,p.request(4,29999,rng));
        assertTrue(p.request(4,30000,rng)>=0);
        p.success(30100);
        assertEquals(0,p.pending);
    }
    @Test void migrateDisabledProviderAndKeepItsWeights(){
        p.enabled=new int[]{0,0,0,0,1,1,1};
        for(int i=0;i<10;i++)p.weights[i]=new int[]{20,30,10,40,0,0,0};
        p.settings[7]=2;p.settings[9]=2;p.migrate();
        assertEquals(3,p.request(0,100,rng));
        p.enabled[3]=0;assertEquals(-1,p.request(0,100,rng));p.enabled[0]=1;assertEquals(0,p.request(0,200,rng));
        assertArrayEquals(new int[]{100,0,0,0},p.weights[0]);
        assertEquals(5,p.settings[7]);assertEquals(1,p.settings[9]);
    }
    @Test void disabledAndZero(){
        p.enabled[0]=0;
        p.chance[1]=100;
        assertEquals(3,p.request(0,100,rng));
        for(int i=1;i<100;i++)assertEquals(3,p.request(1,i*100,rng));
        p.chance[1]=0;
        assertEquals(-1,p.request(1,10000,rng));
    }
    @Test void defaultRatesGateEachActionBeforeProviderSelection(){
        int[] expected={100,85,65,100,5,5,10,5,10,30};
        for(int a=0;a<expected.length;a++){
            for(int i=0;i<100;i++){
                int slot=i;
                var random=new Random(263){@Override public double nextDouble(double bound){return slot*bound/100;}};
                assertEquals(i<expected[a],p.request(a,10000L*(i+1),random)>=0,"action "+a+" slot "+i);
            }
        }
    }
    @Test void eachMenuUsesTheSameFixedDistribution(){
        for(int a=0;a<4;a++){
            int[] counts=new int[15];
            for(int i=0;i<100;i++){
                int slot=i;
                var random=new Random(){
                    @Override public double nextDouble(double bound){return 0;}
                    @Override public int nextInt(int n){return slot%n;}
                };
                int brand=p.request(a,100,random);
                assertTrue(brand>=0);
                counts[new Challenge.Draws().draw(brand,a,random)]++;
            }
            assertEquals(85,counts[0]);assertEquals(12,counts[6]);assertEquals(3,counts[14]);
        }
    }
    @Test void splitImageWingAndEdges(){
        var answer=GridAnswer.SHUTTLE;
        assertFalse(answer.accepts(0x0888));
        assertTrue(answer.accepts(0x08c8));
        assertTrue(answer.accepts(0x0ccc));
        assertFalse(answer.accepts(0x88c8));
    }
    @Test void noVisibleDuplicatesAndCorrectReplacement(){
        SceneDeck d=new SceneDeck();int last=-1;
        for(int n=0;n<1000;n++){
            int t=d.nextTarget(rng);assertNotEquals(last,t);last=t;
            int[] cells=new int[9];
            for(int i=0;i<9;i++)cells[i]=d.draw(rng,t,i<2,cells);
            var history=new java.util.HashSet<Integer>();for(int cell:cells)history.add(cell);
            for(int j=0;j<7;j++){
                assertEquals(9,java.util.Arrays.stream(cells).distinct().count());
                assertEquals(9,java.util.Arrays.stream(cells).mapToObj(i->SceneDeck.scene(i).site()).distinct().count());
                int next=d.draw(rng,t,j<4,cells,history);
                assertEquals(j<4,SceneDeck.matches(next,t));
                for(int id:cells){assertNotEquals(id,next);assertNotEquals(SceneDeck.scene(id).site(),SceneDeck.scene(next).site());}
                assertTrue(history.add(next),"repeated "+SceneDeck.scene(next));
                cells[0]=next;
            }
        }
    }
    @Test void staticBiomesAndStructures(){
        SceneDeck d=new SceneDeck();var topics=new java.util.HashSet<Integer>();
        for(int n=0;n<1000;n++){
            int t=d.nextTarget(rng,false);topics.add(t);
            int[] cells=new int[9];
            for(int i=0;i<9;i++){
                boolean hit=i>=9-d.maxMatches(t);
                cells[i]=d.draw(rng,t,hit,cells);
                assertEquals(hit,SceneDeck.matches(cells[i],t));
                if(!hit&&(t==11||t==14))assertFalse(java.util.Set.of("wild4_16.jpg","wild4_17.jpg").contains(SceneDeck.scene(cells[i]).file()));

            }
            assertEquals(9,java.util.Arrays.stream(cells).mapToObj(i->SceneDeck.scene(i).site()).distinct().count());
        }
        assertTrue(topics.containsAll(java.util.List.of(3,11,13,14,15,16,17,19)));
    }
    @Test void fullDeckBeforeRepeats(){
        SceneDeck d=new SceneDeck();var ids=new java.util.HashSet<Integer>();
        for(int i=0;i<SceneDeck.catalog.size();i++)assertTrue(ids.add(d.single(rng)));
        assertEquals(SceneDeck.catalog.size(),ids.size());
        for(int id:ids)assertNotNull(SceneDeck.class.getResource("/assets/humanverification/photos/"+SceneDeck.scene(id).file()));
    }
    @Test void emptyGridAndOmissions(){
        assertTrue(new GridAnswer(0,0).accepts(0));
        assertFalse(new GridAnswer(0,0).accepts(1));
        assertFalse(new GridAnswer(5,2).accepts(3));
    }
}
