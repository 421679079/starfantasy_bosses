package com.starfantasy.bosses.entity.voidworm;

public record VoidWormHopeTiming(double movieStartSeconds,double overworldSeconds,double netherSeconds,
                                 double endSeconds,double bloomSeconds) {
    public static final VoidWormHopeTiming DEFAULT=new VoidWormHopeTiming(9,5,2,2,3);
    public double durationTicks(){return (overworldSeconds+netherSeconds+endSeconds+bloomSeconds)*20;}
    public double startTicks(){return movieStartSeconds*20;}
    public double sourceTime(double seconds) {
        if(seconds<=0)return 0;
        if(seconds<overworldSeconds)return seconds/overworldSeconds*18;
        seconds-=overworldSeconds;
        if(seconds<netherSeconds)return 18+seconds/netherSeconds*5;
        seconds-=netherSeconds;
        if(seconds<endSeconds)return 23+seconds/endSeconds*4;
        return 27+Math.min(1,(seconds-endSeconds)/bloomSeconds)*3;
    }
}
