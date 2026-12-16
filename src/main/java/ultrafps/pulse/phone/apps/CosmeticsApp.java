package ultrafps.pulse.phone.apps;

import ultrafps.pulse.cosmetics.*;
import java.awt.*;
import java.util.List;
import fr.zeffut.mcphone.client.ui.*;

/** Fixed-price earned-token wardrobe, with the same animated 3D meshes that appear in-world. */
public final class CosmeticsApp extends GameApp {
    private CosmeticCatalog.Slot slot=CosmeticCatalog.Slot.HAT;
    private String selected="fern_cap",notice="";
    private boolean settings,ownedOnly,dragging;
    private double yaw=-.35,dragYaw;
    public CosmeticsApp(){super("pulse_cosmetics","Cosmetics");}
    private CosmeticsState state(){return PhoneGameStore.get().cosmetics;}
    @Override public void onOpen(){settings=false;notice="";}
    @Override public boolean back(){if(settings){settings=false;return true;}return super.back();}
    @Override public boolean animating(){return !settings&&state().animations;}
    private void select(CosmeticCatalog.Item item){selected=item.id();slot=item.slot();yaw=slot==CosmeticCatalog.Slot.CAPE?Math.PI+.35:-.35;notice="";}
    private boolean change(java.util.function.Consumer<CosmeticsState> update){boolean saved=Boolean.TRUE.equals(PhoneGameStore.transaction(root->{update.accept(root.cosmetics);return true;}));if(saved)CosmeticsClient.changed();else notice="The save could not be written; your previous wardrobe is kept.";return saved;}
    private void purchase(){var item=CosmeticCatalog.find(selected);boolean saved=Boolean.TRUE.equals(PhoneGameStore.transaction(root->CosmeticPurchases.buy(root.cosmetics,root.wallet,selected,System.currentTimeMillis(),true)));if(saved){notice=item.name()+" added and equipped.";CosmeticsClient.changed();}else notice=state().own(selected)?"Already in your wardrobe.":"Not enough EM, or the save could not be written.";}
    private CosmeticsLook preview(CosmeticCatalog.Item item){CosmeticsLook current=state().look();return new CosmeticsLook(item.slot()==CosmeticCatalog.Slot.HAT?item.id():current.hat(),item.slot()==CosmeticCatalog.Slot.GLASSES?item.id():current.glasses(),item.slot()==CosmeticCatalog.Slot.CAPE?item.id():current.cape(),item.slot()==CosmeticCatalog.Slot.PET?item.id():current.pet());}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Cosmetics",null,null);pill(g,c,settings?"Shop":"Settings",218,43,57,26,Ui.card2(),Ui.text2(),()->settings=!settings);
        if(settings){settings(g,c);return;}
        for(var value:CosmeticCatalog.Slot.values()){double x=12+value.ordinal()*66;pill(g,c,value.label,x,82,60,29,slot==value?Ui.ACCENT:Ui.card2(),slot==value?Color.WHITE:Ui.text(),()->select(CosmeticCatalog.in(value).getFirst()));}
        var s=state();var root=PhoneGameStore.get();Ui.text(g,AppPaint.number(root.wallet.balance)+" EM",261,129,Ui.font(700,12),AppPaint.GREEN,Ui.Align.RIGHT);c.button(174,114,94,22,()->PhoneOS.get().open("pulse_wallet"));Ui.text(g,s.owned.size()+" / "+CosmeticCatalog.ITEMS.size()+" owned",16,129,Ui.font(500,10),Ui.text2());
        var item=CosmeticCatalog.find(selected);double time=s.animations?c.time:0;boolean pet=item.slot()==CosmeticCatalog.Slot.PET;
        CosmeticPreview.draw(g,12,140,256,199,pet?CosmeticMesh.build(item.id(),time,.2):CosmeticMesh.mannequin(preview(item),time),yaw,pet);
        Ui.text(g,"Drag to turn the 3D preview",140,331,Ui.font(400,9),new Color(0x45626a),Ui.Align.CENTER);
        List<CosmeticCatalog.Item> items=CosmeticCatalog.in(slot);for(int i=0;i<items.size();i++){
            var row=items.get(i);if(ownedOnly&&!s.own(row.id()))continue;double x=12+i%2*133,y=350+i/2*57;boolean chosen=row.id().equals(selected);Ui.fill(g,chosen?Ui.alpha(new Color(row.color()),.27):Ui.card(),x,y,123,50,11);Ui.fill(g,new Color(row.color()),x+8,y+11,6,28,2);
            Ui.text(g,row.name(),x+20,y+22,Ui.fit(g,row.name(),600,12,9,98),Ui.text());String label=s.own(row.id())?(s.equipped(slot).equals(row.id())?"Equipped":"Owned"):AppPaint.number(row.price())+" EM";Ui.text(g,label,x+20,y+40,Ui.font(500,9),s.own(row.id())?AppPaint.GREEN:Ui.text2());c.button(x,y,123,50,()->select(row));
        }
        Ui.text(g,item.name(),18,482,Ui.font(700,16),Ui.text());var lines=Ui.wrap(g,notice.isEmpty()?item.description():notice,Ui.font(400,11),244);for(int i=0;i<Math.min(3,lines.size());i++)Ui.text(g,lines.get(i),18,503+i*14,Ui.font(400,11),notice.isEmpty()?Ui.text2():AppPaint.GREEN);
        boolean own=s.own(selected),equipped=s.equipped(slot).equals(selected);String label=own?(equipped?"Unequip":"Equip"):"Buy & equip · "+AppPaint.number(item.price())+" EM";
        pill(g,c,label,18,543,244,34,own||root.wallet.balance>=item.price()?AppPaint.GREEN:Ui.card2(),own||root.wallet.balance>=item.price()?Color.WHITE:Ui.text2(),()->{if(own){if(change(v->v.equip(slot,equipped?"":selected)))notice=equipped?"Put away for now.":"Equipped.";}else purchase();});
    }
    private void settings(Graphics2D g,Ctx c){var s=state();AppPaint.center(g,"Your wardrobe",140,117,23,Ui.text());AppPaint.center(g,"Choose what appears in your world.",140,141,11,Ui.text2());
        toggle(g,c,"Show my cosmetics on my screen",164,s.showOwn,()->change(v->v.showLocally(!v.showOwn)));toggle(g,c,"Show other Pulse cosmetics",207,s.showFriends,()->change(v->v.showFriends=!v.showFriends));toggle(g,c,"Share my equipped look",250,s.sharing(),()->change(v->v.share(!v.sharing())));toggle(g,c,"Show following pets locally",293,s.showPets,()->change(v->v.showPetsLocally(!v.showPets)));toggle(g,c,"Animate accessories",336,s.animations,()->change(v->v.animations=!v.animations));
        pill(g,c,"Pet side: "+(s.petSide==1?"Right":"Left"),18,384,244,32,Ui.card2(),Ui.text(),()->change(v->v.petSide=-v.petSide));pill(g,c,ownedOnly?"Catalog: owned only":"Catalog: all designs",18,425,244,32,Ui.card2(),Ui.text(),()->ownedOnly=!ownedOnly);
        var text=Ui.wrap(g,"Real 3D accessories attach to your player. Other viewers need Pulse; vanilla cannot render these models. "+CosmeticsClient.sharingStatus()+".",Ui.font(400,10),239);for(int i=0;i<Math.min(5,text.size());i++)Ui.text(g,text.get(i),21,481+i*12,Ui.font(400,10),Ui.text2());pill(g,c,"Back to the shop",18,547,244,32,Ui.ACCENT,Color.WHITE,()->settings=false);
    }
    private void toggle(Graphics2D g,Ctx c,String label,double y,boolean value,Runnable action){pill(g,c,label+"  "+(value?"ON":"OFF"),18,y,244,36,value?Ui.alpha(AppPaint.GREEN,.22):Ui.card2(),Ui.text(),action);}
    @Override public boolean dragStart(double x,double y,boolean horizontal){if(settings||x<12||x>268||y<140||y>339)return false;dragging=true;dragYaw=yaw;return true;}
    @Override public void drag(double dx,double dy){if(dragging)yaw=dragYaw+dx*.015;}
    @Override public void dragEnd(double vx,double vy){dragging=false;}
}
