package ultrafps.pulse.phone.apps.autopets;

/** A permanent shop creature. Battle damage never writes back to this instance. */
public final class Pet {
    public String id,food="";
    public long uid;
    public int attack,health,xp=1,buyTriggers;
    public Pet(){}
    public Pet(String id,long uid){var d=PetCatalog.species(id);this.id=id;this.uid=uid;attack=d.attack();health=d.health();}
    public int level(){return xp>=6?3:xp>=3?2:1;}
    public void buff(int attack,int health){this.attack=Math.clamp(this.attack+attack,1,99);this.health=Math.clamp(this.health+health,1,99);}
    public Pet copy(){Pet p=new Pet(id,uid);p.food=food;p.attack=attack;p.health=health;p.xp=xp;p.buyTriggers=buyTriggers;return p;}
    public void validate(){
        if(!PetCatalog.PETS.containsKey(id)||uid<1||attack<1||attack>99||health<1||health>99||xp<1||xp>6||buyTriggers<0||buyTriggers>5||food==null||!food.isEmpty()&&!PetCatalog.FOODS.containsKey(food))throw new IllegalArgumentException("Invalid saved pet");
    }
}
