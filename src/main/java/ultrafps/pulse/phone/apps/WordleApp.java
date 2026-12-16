package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.util.*;
import fr.zeffut.mcphone.client.ui.*;

public final class WordleApp extends GameApp {
    private String status="A new five-letter word each UTC day";
    public WordleApp(){super("pulse_wordle","Wordle");}
    @Override public void onOpen(){var s=state();status=s.finished()?(s.wonToday?"Solved in "+s.guesses.size()+"!":"Today's word was "+WordDictionary.answer(EMRewards.today()).toUpperCase(Locale.ROOT)):"A new five-letter word each UTC day";}
    private WordPuzzleState state(){WordPuzzleState s=PhoneGameStore.get().words;s.day(EMRewards.today());return s;}
    private void input(char letter){var s=state();if(!s.finished()&&s.draft.length()<5){int col=s.draft.length();s.draft+=Character.toLowerCase(letter);feedback.press(39+col*42,125+s.guesses.size()*41,36,35,Ui.ACCENT);}}
    private void backspace(){var s=state();if(!s.finished()&&!s.draft.isEmpty())s.draft=s.draft.substring(0,s.draft.length()-1);}
    private void submit(){
        var s=state();if(s.draft.length()!=5){status="Enter five letters";return;}
        if(!WordDictionary.words().contains(s.draft)){status="That word isn't in the dictionary";feedback.note("Not in the guess list · try another word",AppPaint.PINK);return;}
        boolean result=Boolean.TRUE.equals(PhoneGameStore.transaction(v->v.words.guess(v.words.draft,WordDictionary.answer(EMRewards.today()),WordDictionary.words())));
        if(result){s=state();status=s.wonToday?"Solved in "+s.guesses.size()+"!":s.finished()?"Today's word was "+WordDictionary.answer(EMRewards.today()).toUpperCase(Locale.ROOT):"Keep going — every color is a clue";int[] marks=WordPuzzleState.marks(s.guesses.getLast(),WordDictionary.answer(EMRewards.today()));int green=0,yellow=0;for(int mark:marks){if(mark==2)green++;else if(mark==1)yellow++;}feedback.note(s.wonToday?"Solved! Your result is saved.":green+" green · "+yellow+" yellow · narrow it down",AppPaint.GREEN);}
    }
    @Override public void onClose(){PhoneGameStore.save();}
    @Override public boolean charTyped(char value){if(value>='a'&&value<='z'||value>='A'&&value<='Z'){input(value);return true;}return false;}
    @Override public boolean keyPressed(int key,int mods){if(key==259){backspace();return true;}if(key==257||key==335){submit();return true;}return false;}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Wordle",null,null);var s=state();String answer=WordDictionary.answer(EMRewards.today());
        AppPaint.center(g,EMRewards.today()+" · "+s.won+" wins · "+s.streak+" streak",140,109,10,Ui.text2());
        Map<Character,Integer> keys=new HashMap<>();
        for(int row=0;row<6;row++){
            String word=row<s.guesses.size()?s.guesses.get(row):row==s.guesses.size()?s.draft:"";
            int[] marks=row<s.guesses.size()?WordPuzzleState.marks(word,answer):null;
            for(int col=0;col<5;col++){
                Color fill=marks==null?Ui.card2():mark(marks[col]);double x=39+col*42,y=125+row*41;
                Ui.fill(g,fill,x,y,36,35,5);
                feedback.button(g,x,y,36,35,5);
                if(col<word.length()){
                    char letter=word.charAt(col);AppPaint.center(g,Character.toString(letter).toUpperCase(Locale.ROOT),x+18,y+25,21,marks==null?Ui.text():Color.WHITE);
                    if(marks!=null)keys.merge(letter,marks[col],Math::max);
                }
            }
        }
        AppPaint.center(g,status,140,387,9,Ui.text2());
        feedback.caption(g,12,370,256);
        String[] rows={"QWERTYUIOP","ASDFGHJKL","ZXCVBNM"};
        for(int row=0;row<3;row++){
            String letters=rows[row];double width=letters.length()*25-3,x=(280-width)/2,y=409+row*40;
            for(int i=0;i<letters.length();i++){
                char letter=letters.charAt(i);Integer known=keys.get(Character.toLowerCase(letter));
                Color fill=known==null?Ui.card2():mark(known);pill(g,c,Character.toString(letter),x+i*25,y,22,34,fill,known==null?Ui.text():Color.WHITE,()->input(letter));
            }
        }
        pill(g,c,"Delete",14,537,99,31,Ui.card2(),Ui.text(),this::backspace);
        pill(g,c,s.finished()?"Finished":"Enter",128,537,138,31,s.finished()?Ui.card2():Ui.ACCENT,s.finished()?Ui.text2():Color.WHITE,this::submit);
    }
    private static Color mark(int value){return new Color(value==2?0x4b986c:value==1?0xc19e40:0x68717d);}
}
