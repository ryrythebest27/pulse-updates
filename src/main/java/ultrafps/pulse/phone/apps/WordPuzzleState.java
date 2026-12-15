package ultrafps.pulse.phone.apps;

import java.time.LocalDate;
import java.util.*;

/** Saved daily five-letter word puzzle; duplicate-letter scoring uses remaining letter counts. */
public final class WordPuzzleState {
    public String date="",draft="";
    public ArrayList<String> guesses=new ArrayList<>();
    public TreeMap<String,Integer> results=new TreeMap<>();
    public int played,won,bestStreak,streak;
    public boolean wonToday;

    public void day(LocalDate today){String next=today.toString();if(!next.equals(date)){date=next;draft="";guesses.clear();wonToday=false;}}
    public boolean finished(){return wonToday||guesses.size()==6;}
    public boolean guess(String word,String answer,Set<String> dictionary){
        if(finished()||word==null)return false;word=word.toLowerCase(Locale.ROOT);
        if(!word.matches("[a-z]{5}")||!dictionary.contains(word))return false;
        guesses.add(word);draft="";wonToday=word.equals(answer);
        if(finished()&&!results.containsKey(date)){
            played++;if(wonToday){won++;streak=results.getOrDefault(LocalDate.parse(date).minusDays(1).toString(),0)>0?streak+1:1;bestStreak=Math.max(bestStreak,streak);}else streak=0;
            results.put(date,wonToday?guesses.size():0);while(results.size()>366)results.pollFirstEntry();
        }
        return true;
    }
    /** 0 absent, 1 present elsewhere, 2 exact. */
    public static int[] marks(String guess,String answer){
        if(guess.length()!=5||answer.length()!=5||!guess.matches("[a-z]{5}")||!answer.matches("[a-z]{5}"))throw new IllegalArgumentException("Five lowercase letters required");
        int[] result=new int[5],remaining=new int[26];
        for(int i=0;i<5;i++)if(guess.charAt(i)==answer.charAt(i))result[i]=2;else remaining[answer.charAt(i)-'a']++;
        for(int i=0;i<5;i++)if(result[i]!=2&&remaining[guess.charAt(i)-'a']>0){result[i]=1;remaining[guess.charAt(i)-'a']--;}
        return result;
    }
    public void validate(){if(date==null||draft==null||!draft.matches("[a-z]{0,5}")||guesses==null||guesses.size()>6||results==null||results.size()>366||played<0||won<0||won>played||streak<0||bestStreak<streak)throw new IllegalArgumentException("Invalid word puzzle save");if(!date.isEmpty())LocalDate.parse(date);for(String word:guesses)if(word==null||!word.matches("[a-z]{5}"))throw new IllegalArgumentException("Invalid saved word");}
}
