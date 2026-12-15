package ultrafps.pulse.phone.apps;

import java.time.LocalDate;

/** Modest virtual EM income. Overflow production is discarded at the daily cap. */
public final class EmeraldGrowerState {
    public static final int DAILY_LIMIT=300;
    public int level=1,todayEarned;
    public long lifetimeEarned,lastUpdate,lastTap;
    public double progress;
    public String day="";

    public double progressPerSecond(){return 1+.12*(level-1);}
    public long upgradeCost(){return Math.round(60*Math.pow(1.6,level-1));}
    public double emPerHour(){return progressPerSecond()*60;}
    public int update(long now,LocalDate today,boolean offline){
        if(!day.equals(today.toString())){day=today.toString();todayEarned=0;progress=Math.min(progress,59.999);}
        if(lastUpdate==0){lastUpdate=now;return 0;}
        long elapsed=Math.max(0,now-lastUpdate);lastUpdate=Math.max(lastUpdate,now);
        double seconds=Math.min(elapsed/1000.0,offline?7200:5);
        if(offline)seconds*=.35;
        if(todayEarned>=DAILY_LIMIT){progress=0;return 0;}
        progress+=seconds*progressPerSecond();
        int earned=(int)Math.min(DAILY_LIMIT-todayEarned,Math.floor(progress/60));
        progress-=earned*60;todayEarned+=earned;lifetimeEarned+=earned;
        if(todayEarned==DAILY_LIMIT)progress=0;
        return earned;
    }
    public boolean tap(long now){if(todayEarned>=DAILY_LIMIT||now-lastTap<200)return false;lastTap=now;progress=Math.min(600,progress+.25);return true;}
    public boolean upgrade(WalletState wallet){if(level>=15||wallet.balance<upgradeCost())return false;long cost=upgradeCost();wallet.balance-=cost;wallet.log("Emerald grower level "+(level+1),-cost);level++;return true;}
    public void validate(){if(level<1||level>15||todayEarned<0||todayEarned>DAILY_LIMIT||lifetimeEarned<0||!Double.isFinite(progress)||progress<0||progress>600||day==null||lastUpdate<0||lastTap<0)throw new IllegalArgumentException("Invalid emerald grower save");if(!day.isEmpty())LocalDate.parse(day);}
}
