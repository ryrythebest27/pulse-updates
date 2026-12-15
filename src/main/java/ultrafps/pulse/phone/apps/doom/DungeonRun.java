package ultrafps.pulse.phone.apps.doom;

import java.util.*;

/** One resumable three-floor run. Room choices, shuffles and rewards share a saved deterministic RNG. */
public final class DungeonRun {
    public static final class CardSlot {
        public int uid;public String id;public boolean upgraded;
        public CardSlot(){}public CardSlot(int uid,String id){this.uid=uid;this.id=id;}
    }
    public static final class Node {
        public int row,col;public String kind,enemy;
        public Node(){}public Node(int row,int col,String kind,String enemy){this.row=row;this.col=col;this.kind=kind;this.enemy=enemy;}
    }
    public String id,dailyKey="",phase="map",note="Choose one of the first three rooms.",result="";
    public long seed,rng;
    public int hero,ascension,unlocks,floor,row=-1,col=1,hp=100,maxHp=100,gold=50,nextUid=1,rooms,kills,turns,cardsPlayed,bossesCleared,removed,bonusStrength;
    public boolean appleUsed,rewardRelic;
    public ArrayList<CardSlot> deck=new ArrayList<>();
    public ArrayList<String> relics=new ArrayList<>(),offers=new ArrayList<>();
    public ArrayList<Node> map=new ArrayList<>();
    public ArrayList<Integer> trail=new ArrayList<>();
    public HashSet<String> markers=new HashSet<>(),seenCards=new HashSet<>(),seenRelics=new HashSet<>();
    public DungeonBattle fight;
    public String roomKind="",shopRelic="";
    public int event;
    public ArrayList<String> stock=new ArrayList<>();
    public DungeonRun(){}
    public DungeonRun(String id,long seed,int hero,int ascension,int unlocks,String daily){
        this.id=id;this.seed=seed;rng=seed;this.hero=hero;this.ascension=ascension;this.unlocks=unlocks;dailyKey=daily;
        for(String card:DungeonCatalog.HEROES[hero].deck())addCard(card,false);addRelic(DungeonCatalog.HEROES[hero].relic());makeMap();
    }
    public int random(int bound){if(bound<1)throw new IllegalArgumentException("Invalid random bound");rng+=0x9e3779b97f4a7c15L;long z=rng;z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;z=(z^(z>>>27))*0x94d049bb133111ebL;return (int)Long.remainderUnsigned(z^(z>>>31),bound);}
    public void shuffle(List<Integer> list){for(int i=list.size()-1;i>0;i--)Collections.swap(list,i,random(i+1));}
    public boolean has(String relic){return relics.contains(relic);}
    public void heal(int amount){hp=Math.min(maxHp,hp+Math.max(0,amount));}
    public CardSlot card(int uid){for(CardSlot slot:deck)if(slot.uid==uid)return slot;return null;}
    public boolean addCard(String id,boolean upgraded){if(!DungeonCatalog.CARDS.containsKey(id)||deck.size()>=60)return false;CardSlot c=new CardSlot(nextUid++,id);c.upgraded=upgraded;deck.add(c);seenCards.add(id);return true;}
    public boolean addRelic(String id){
        if(!DungeonCatalog.RELICS.containsKey(id)||has(id))return false;relics.add(id);seenRelics.add(id);
        if(id.equals("sun")){maxHp=Math.min(300,maxHp+15);heal(15);}if(id.equals("glass")){maxHp=Math.max(30,maxHp-10);hp=Math.min(hp,maxHp);}if(relics.size()>=10)markers.add("collector");return true;
    }
    private void makeMap(){
        map.clear();for(int y=0;y<8;y++)for(int x=0;x<3;x++){
            if(y==7&&x!=1)continue;
            String kind;
            if(y==7)kind="boss";
            else if(y==0)kind="battle";
            else if(y==3&&x==1)kind="treasure";
            else if(y==6&&x==1)kind="rest";
            else{int roll=random(100);kind=roll<48?"battle":roll<62?"event":roll<75?"rest":roll<87?"shop":"elite";}
            String enemy=kind.equals("boss")?DungeonCatalog.BOSSES[floor]:kind.equals("elite")?DungeonCatalog.ELITES[floor]:DungeonCatalog.REGIONS[floor][random(7)];
            map.add(new Node(y,x,kind,enemy));
        }
        // Each floor offers a visible shop, a cache and a camp without forcing the route.
        for(Node n:map)if(n.row==2&&n.col==0)n.kind="shop";
    }
    public boolean reachable(Node node){return phase.equals("map")&&node.row==row+1&&(row<0||Math.abs(node.col-col)<=1||node.row==7);}
    public boolean enter(int index){
        if(index<0||index>=map.size()||!reachable(map.get(index)))return false;
        Node node=map.get(index);row=node.row;col=node.col;trail.add(index);roomKind=node.kind;rooms++;offers.clear();note="";
        switch(node.kind){
            case "battle","elite","boss"->startBattle(node.enemy);
            case "shop"->{phase="shop";stock=new ArrayList<>(cardChoices(3,0));shopRelic=relicChoices(1).stream().findFirst().orElse("");}
            case "rest"->phase="rest";
            case "treasure"->{phase="treasure";offers=new ArrayList<>(relicChoices(3));}
            case "event"->{phase="event";event=random(4);}
            default->throw new IllegalStateException("Unknown room");
        }
        return true;
    }
    private void startBattle(String enemy){
        phase="combat";String minion=null;
        if(roomKind.equals("battle")&&floor>0&&row>=4&&random(100)<24)minion=DungeonCatalog.REGIONS[0][random(7)];
        fight=new DungeonBattle(this,enemy,minion);fight.strength=Math.min(999,fight.strength+bonusStrength);
    }
    public void battleWon(){
        if(!phase.equals("combat"))return;markers.add("first_battle");if(has("bread"))heal(5);
        int gain=18+floor*7+(roomKind.equals("elite")?20:0)+(roomKind.equals("boss")?50:0);gold=Math.min(999999,gold+gain);
        note="Victory · +"+gain+" emeralds";
        if(roomKind.equals("boss")){bossesCleared++;unlocks=Math.max(unlocks,bossesCleared);markers.add("boss_"+bossesCleared);}
        phase="reward";offers=new ArrayList<>(cardChoices(3,roomKind.equals("battle")?0:roomKind.equals("elite")?1:2));rewardRelic=false;
    }
    public List<String> cardChoices(int count,int minimumRarity){
        ArrayList<String> available=new ArrayList<>();for(var card:DungeonCatalog.CARDS.values())if(card.unlock()<=unlocks&&card.rarity()>=minimumRarity)available.add(card.id());
        ArrayList<String> selected=new ArrayList<>();while(selected.size()<count&&!available.isEmpty()){
            int total=0;for(String id:available)total+=weight(DungeonCatalog.CARDS.get(id).rarity());int ticket=random(total),at=0;
            for(int i=0;i<available.size();i++){ticket-=weight(DungeonCatalog.CARDS.get(available.get(i)).rarity());if(ticket<0){at=i;break;}}
            String choice=available.remove(at);selected.add(choice);seenCards.add(choice);
        }return selected;
    }
    private int weight(int rarity){return new int[]{60,28,10+floor*3,2+floor}[rarity];}
    private List<String> relicChoices(int count){
        ArrayList<String> choices=new ArrayList<>();for(var relic:DungeonCatalog.RELICS.values())if(!has(relic.id())&&!Set.of("stout","lantern","quiver","coil").contains(relic.id()))choices.add(relic.id());
        ArrayList<String> picked=new ArrayList<>();while(!choices.isEmpty()&&picked.size()<count){String id=choices.remove(random(choices.size()));picked.add(id);seenRelics.add(id);}return picked;
    }
    public boolean chooseReward(int index){
        if(!phase.equals("reward")||index< -1||index>=offers.size())return false;
        if(rewardRelic){if(index>=0)addRelic(offers.get(index));nextFloor();return true;}
        if(index>=0&&!addCard(offers.get(index),false))return false;
        offers.clear();
        if(roomKind.equals("boss")){
            if(floor==2){finish(true,"The End Architect falls");return true;}
            offers=new ArrayList<>(relicChoices(3));rewardRelic=true;if(offers.isEmpty())nextFloor();
        }else{if(roomKind.equals("elite")){var relic=relicChoices(1);if(!relic.isEmpty())addRelic(relic.getFirst());}leaveRoom();}
        return true;
    }
    private void nextFloor(){floor++;heal((int)Math.ceil(maxHp*.3)+(has("waystone")?15:0));row=-1;col=1;trail.clear();fight=null;phase="map";offers.clear();rewardRelic=false;makeMap();note="A new floor. Your deck and relics travel with you.";}
    public boolean claimTreasure(int index){if(!phase.equals("treasure")||index<0||index>=offers.size())return false;addRelic(offers.get(index));leaveRoom();return true;}
    public int price(int base){return (int)Math.ceil(base*(has("lens")?.8:1));}
    public int cardPrice(String id){return price(new int[]{35,55,85,130}[DungeonCatalog.CARDS.get(id).rarity()]);}
    public int relicPrice(){return shopRelic.isEmpty()?0:price(105+DungeonCatalog.RELICS.get(shopRelic).rarity()*25);}
    public int removalPrice(){return price(35+removed*15);}
    public boolean buyCard(int index){
        if(!phase.equals("shop")||index<0||index>=stock.size())return false;String id=stock.get(index);if(id.isEmpty()||gold<cardPrice(id)||deck.size()>=60)return false;
        gold-=cardPrice(id);addCard(id,false);stock.set(index,"");return true;
    }
    public boolean buyRelic(){if(!phase.equals("shop")||shopRelic.isEmpty()||gold<relicPrice())return false;gold-=relicPrice();addRelic(shopRelic);shopRelic="";return true;}
    public boolean removeCard(int uid){if(!phase.equals("shop")||deck.size()<=5||gold<removalPrice()||card(uid)==null)return false;gold-=removalPrice();deck.remove(card(uid));removed++;return true;}
    public boolean rest(){if(!phase.equals("rest"))return false;heal((int)Math.ceil(maxHp*.25)+(has("kettle")?8:0));leaveRoom();return true;}
    public boolean upgrade(int uid){if(!phase.equals("rest")||card(uid)==null||card(uid).upgraded)return false;card(uid).upgraded=true;if(has("kettle"))heal(10);leaveRoom();return true;}
    public boolean eventChoice(int option){
        if(!phase.equals("event")||option<0||option>1)return false;
        switch(event){
            case 0->{if(option==0){if(hp<=12||deck.size()>=60)return false;hp-=12;var cards=cardChoices(1,1);if(!cards.isEmpty())addCard(cards.getFirst(),true);}else heal(6);}
            case 1->{if(option==0){maxHp=Math.max(30,maxHp-8);hp=Math.min(hp,maxHp);gold=Math.min(999999,gold+45);}else heal(12);}
            case 2->{if(option==0){int count=0;for(var card:deck)if(!card.upgraded&&count++<2)card.upgraded=true;}else{bonusStrength=Math.min(10,bonusStrength+1);}}
            case 3->{if(option==0){roomKind="elite";startBattle(DungeonCatalog.ELITES[floor]);return true;}else{maxHp=Math.min(300,maxHp+5);heal(5);}}
            default->throw new IllegalStateException("Unknown event");
        }
        leaveRoom();return true;
    }
    public boolean leaveRoom(){if(!Set.of("rest","shop","event","treasure","reward").contains(phase)||phase.equals("reward")&&roomKind.equals("boss"))return false;phase="map";fight=null;offers.clear();return true;}
    public void finish(boolean won,String reason){phase=won?"won":"lost";result=reason;if(won){markers.add("victory");if(!dailyKey.isEmpty())markers.add("daily");if(ascension>=5)markers.add("ascender");}}
    public boolean finished(){return phase.equals("won")||phase.equals("lost");}
    public int score(){return Math.max(0,rooms*100+kills*30+bossesCleared*500+hp*5+gold*2-turns*2+ascension*200+(phase.equals("won")?2000:0));}
    public void validate(){
        if(!ultrafps.pulse.phone.apps.FriendBoardSession.uuid(id)||!Set.of("map","combat","shop","rest","reward","event","treasure","won","lost").contains(phase)||hero<0||hero>3||ascension<0||ascension>20||unlocks<0||unlocks>3||floor<0||floor>2||row< -1||row>7||col<0||col>2||maxHp<30||maxHp>300||hp<0||hp>maxHp||gold<0||gold>999999||nextUid<1||nextUid>1000||deck==null||deck.size()<5||deck.size()>60||relics==null||relics.size()>16||map==null||map.size()!=22||offers==null||offers.size()>3||stock==null||stock.size()>3||markers==null||seenCards==null||seenRelics==null||dailyKey==null||note==null||note.length()>200||result==null||result.length()>120)throw new IllegalArgumentException("Invalid dungeon run");
        if(!dailyKey.isEmpty())java.time.LocalDate.parse(dailyKey);
        if(!DungeonCatalog.FEATS.containsAll(markers))throw new IllegalArgumentException("Invalid dungeon achievement");
        for(int stat:new int[]{rooms,kills,turns,cardsPlayed,bossesCleared,removed,bonusStrength})if(stat<0||stat>100000)throw new IllegalArgumentException("Invalid run statistic");
        if(rooms>24||kills>48||turns>2400||cardsPlayed>96000||bossesCleared>3||removed>100||bonusStrength>10)throw new IllegalArgumentException("Dungeon statistic exceeds progression limits");
        HashSet<Integer> ids=new HashSet<>();for(var c:deck)if(c==null||c.uid<1||c.uid>=nextUid||!ids.add(c.uid)||!DungeonCatalog.CARDS.containsKey(c.id))throw new IllegalArgumentException("Invalid dungeon deck");
        if(new HashSet<>(relics).size()!=relics.size()||!DungeonCatalog.RELICS.keySet().containsAll(relics)||!DungeonCatalog.CARDS.keySet().containsAll(seenCards)||!DungeonCatalog.RELICS.keySet().containsAll(seenRelics))throw new IllegalArgumentException("Invalid dungeon collection");
        HashSet<String> nodes=new HashSet<>();for(var n:map)if(n==null||n.row<0||n.row>7||n.col<0||n.col>2||n.row==7&&n.col!=1||!nodes.add(n.row+":"+n.col)||!Set.of("battle","elite","boss","shop","rest","event","treasure").contains(n.kind)||!DungeonCatalog.ENEMIES.containsKey(n.enemy))throw new IllegalArgumentException("Invalid dungeon map");
        if(trail==null||trail.size()!=row+1)throw new IllegalArgumentException("Invalid dungeon route");int lastCol=1;for(int step=0;step<trail.size();step++){int index=trail.get(step);if(index<0||index>=map.size()||map.get(index).row!=step||step>0&&step<7&&Math.abs(map.get(index).col-lastCol)>1)throw new IllegalArgumentException("Invalid dungeon route");lastCol=map.get(index).col;}if(!trail.isEmpty()&&lastCol!=col)throw new IllegalArgumentException("Dungeon route position mismatch");
        for(String choice:offers)if(!(rewardRelic||phase.equals("treasure")?DungeonCatalog.RELICS.containsKey(choice):DungeonCatalog.CARDS.containsKey(choice)))throw new IllegalArgumentException("Invalid dungeon reward");
        for(String id:stock)if(!id.isEmpty()&&!DungeonCatalog.CARDS.containsKey(id))throw new IllegalArgumentException("Invalid shop stock");
        if(!shopRelic.isEmpty()&&!DungeonCatalog.RELICS.containsKey(shopRelic))throw new IllegalArgumentException("Invalid shop relic");
        if(phase.equals("combat")){if(fight==null)throw new IllegalArgumentException("Missing combat");fight.validate(this);}
    }
}
