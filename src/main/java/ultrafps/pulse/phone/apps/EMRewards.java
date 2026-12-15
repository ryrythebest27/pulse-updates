package ultrafps.pulse.phone.apps;
import java.time.*;
public final class EMRewards {
    private EMRewards(){}
    public static LocalDate today(){return LocalDate.now(ZoneOffset.UTC);}
    public static boolean daily(){String day=today().toString();return Boolean.TRUE.equals(PhoneGameStore.transaction(s->{if(s.wallet.lastDaily.compareTo(day)>=0||!s.wallet.reward("daily:"+day,250,"Daily bonus"))return false;s.wallet.lastDaily=day;return true;}));}
    public static boolean steps(int threshold){long reward=switch(threshold){case 1000->50;case 5000->150;case 10000->250;default->0;};if(reward==0||PhoneGameStore.get().fitness.day(today()).steps<threshold)return false;return PhoneGameStore.reward("steps:"+today()+":"+threshold,reward,"Walking goal "+threshold);}
    public static long puzzleReward(){return puzzleReward(PhoneGameStore.get());}
    public static long puzzleReward(PhoneGameState s){if(s.blocks.moves<6||s.wallet.rewards.contains("blocks:"+s.blocks.run))return 0;long earned=s.wallet.dailyEarned.getOrDefault("blocks:"+today(),0L);return Math.max(0,Math.min(400-earned,Math.min(200,s.blocks.score/100)));}
    public static boolean puzzle(){return Boolean.TRUE.equals(PhoneGameStore.transaction(s->{long em=puzzleReward();if(em<=0||!s.wallet.reward("blocks:"+s.blocks.run,em,"Block Blast "+today()))return false;s.wallet.dailyEarned.merge("blocks:"+today(),em,Long::sum);return true;}));}
    public static boolean newPuzzle(){return Boolean.TRUE.equals(PhoneGameStore.transaction(s->{long em=puzzleReward(s);if(em>0){if(!s.wallet.reward("blocks:"+s.blocks.run,em,"Block Blast "+today()))return false;s.wallet.dailyEarned.merge("blocks:"+today(),em,Long::sum);}s.blocks.restart();return true;}));}
}
