package com.niuqu.humanverification;

import java.util.*;

/** Default policy; one uninterrupted session per action, successful first attempts. */
public class Distribution {
    public static void main(String[] args){
        for(int a=0;a<10;a++){
            var rng=new Random(26300+a);
            var policy=new Policy();
            var draws=new Challenge.Draws();
            int[] brands=new int[4], kinds=new int[Challenge.COUNT], follow=new int[4];
            int previous=-1,repeats=0,manual=0;
            var last=new ArrayDeque<Integer>();int recent=0;
            for(int i=1;i<=100000;i++){
                long now=10000L*i;
                int b=policy.request(a,now,rng);
                if(b<0)continue;
                brands[b]++;
                int k=draws.draw(b,a,rng);
                kinds[k]++;
                if(k==previous)repeats++;
                if(last.contains(k))recent++;
                last.add(k);if(last.size()>5)last.remove();previous=k;
                if(k==0&&rng.nextInt(100)<policy.settings[0])follow[policy.pick(policy.extra,1,rng)]++;
                if(k==6&&rng.nextInt(100)>=policy.settings[3])manual++;
                if(a>=4)policy.success(now);
            }
            System.out.printf("%d hits=%d brands=%s adjacent=%d last5=%d follow=%s manual=%d kinds=%s%n",a,Arrays.stream(kinds).sum(),Arrays.toString(brands),repeats,recent,Arrays.toString(follow),manual,Arrays.toString(kinds));
        }
    }
}
