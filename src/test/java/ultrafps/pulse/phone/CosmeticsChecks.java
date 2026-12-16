package ultrafps.pulse.phone;

import ultrafps.pulse.cosmetics.*;
import ultrafps.pulse.phone.apps.*;
import com.google.gson.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** No Minecraft launch, network, microphone or audio output is used by these checks. */
public final class CosmeticsChecks {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static void yes(boolean okay,String what){checks++;if(!okay)throw new AssertionError(what);}
    private static void rejects(Runnable action,String what){boolean rejected=false;try{action.run();}catch(RuntimeException e){rejected=true;}yes(rejected,what);}
    public static final class Saved {public CosmeticsState cosmetics=new CosmeticsState();public WalletState wallet=new WalletState();void validate(){cosmetics.validate();wallet.validate();}}
    public static void main(String[] args)throws Exception{
        purchases();sharing();wire();following();meshes(Path.of(args[0]));saves(Path.of(args[0]));System.out.println("COSMETICS CHECKS="+checks+" PASS");
    }
    private static void sharing(){
        CosmeticsState s=new CosmeticsState();WalletState w=new WalletState();w.balance=10000;CosmeticPurchases.buy(s,w,"fern_cap",1800000000000L,true);CosmeticPurchases.buy(s,w,"pocket_fox",1800000000000L,true);
        s.showOwn=false;yes(s.sharedLook().equals(CosmeticsLook.EMPTY),"Old hidden-own save remains private after update");s.showLocally(true);yes(!s.sharing()&&s.sharedLook().equals(CosmeticsLook.EMPTY),"Turning local visibility on cannot silently enable sharing");s.share(true);s.showLocally(false);yes(!s.showOwn&&s.sharedLook().hat().equals("fern_cap")&&s.sharedLook().pet().equals("pocket_fox"),"Local preview can be hidden while sharing actual equipped accessories");
        s.showPetsLocally(false);yes(s.look().pet().isEmpty()&&s.sharedLook().pet().equals("pocket_fox"),"Local pet visibility does not unequip or stop remote pets");s.share(false);yes(s.sharedLook().equals(CosmeticsLook.EMPTY)&&s.pet.equals("pocket_fox"),"Disabling sharing clears public appearance without deleting gear");
        s.shareOwn=null;s.sharePet=null;s.showOwn=true;s.showPets=false;yes(s.sharedLook().hat().equals("fern_cap")&&s.sharedLook().pet().isEmpty(),"Legacy hidden-pet preference remains private on migration");s.showPetsLocally(true);yes(s.look().pet().equals("pocket_fox")&&s.sharedLook().pet().isEmpty(),"Viewing a legacy-hidden pet locally does not start sharing it");s.share(true);yes(s.sharedLook().pet().equals("pocket_fox"),"Explicit share look publishes all equipped catalog IDs");
        s.showLocally(false);var restored=JSON.fromJson(JSON.toJson(s),CosmeticsState.class);restored.validate();yes(restored.sharedLook().equals(s.sharedLook())&&!restored.showOwn&&restored.sharing(),"Visibility and sharing remain independent across save/resume");
    }
    private static void purchases(){
        CosmeticsState s=new CosmeticsState();WalletState wallet=new WalletState();s.validate();long before=wallet.balance;
        yes(CosmeticPurchases.buy(s,wallet,"fern_cap",1800000000000L,true),"First fixed-price purchase succeeds");yes(wallet.balance==before-350&&s.hat.equals("fern_cap")&&s.receipts.size()==1,"Purchase debits, records and equips together");
        yes(!CosmeticPurchases.buy(s,wallet,"fern_cap",1800000000001L,true)&&wallet.balance==150&&s.receipts.size()==1,"Duplicate purchase cannot charge twice");
        yes(!CosmeticPurchases.buy(s,wallet,"prism_wisp",1800000000001L,true)&&wallet.balance==150&&!s.own("prism_wisp"),"Insufficient funds leave both objects unchanged");
        yes(!CosmeticPurchases.buy(s,wallet,"unknown",1800000000001L,true)&&wallet.balance==150,"Unknown item rejected");
        yes(!s.equip(CosmeticCatalog.Slot.CAPE,"fern_cap")&&!s.equip(CosmeticCatalog.Slot.PET,"prism_wisp"),"Wrong slot and unowned equip rejected");yes(s.equip(CosmeticCatalog.Slot.HAT,"")&&s.hat.isEmpty()&&s.own("fern_cap"),"Unequip preserves ownership");
        wallet.balance=100000;
        Set<String> ids=new HashSet<>();for(var item:CosmeticCatalog.ITEMS){yes(ids.add(item.id())&&item.price()>0&&item.price()<=10000,"Fixed bounded catalog item "+item.id());if(!s.own(item.id()))yes(CosmeticPurchases.buy(s,wallet,item.id(),1800000000010L,true),"Purchase each design "+item.id());s.validate();wallet.validate();}
        yes(s.owned.size()==16&&s.receipts.size()==16,"One receipt per item");
        for(var slot:CosmeticCatalog.Slot.values())yes(s.equip(slot,CosmeticCatalog.in(slot).getFirst().id()),"All slots can be equipped");
        var restored=JSON.fromJson(JSON.toJson(s),CosmeticsState.class);restored.validate();yes(restored.look().equals(s.look())&&restored.owned.equals(s.owned),"Saved wardrobe preserves all items/equips");
        restored.owned.add("https://evil.example/model");rejects(restored::validate,"Unknown owned model rejected");
        var invalid=JSON.fromJson(JSON.toJson(s),CosmeticsState.class);invalid.receipts.getFirst().price++;rejects(invalid::validate,"Altered fixed-price receipt rejected");
        invalid=JSON.fromJson(JSON.toJson(s),CosmeticsState.class);invalid.receipts.add(invalid.receipts.getFirst());rejects(invalid::validate,"Replayed receipt rejected");
        var unowned=new CosmeticsState();unowned.hat="fern_cap";rejects(unowned::validate,"Unowned appearance cannot load as local equipment");
        unowned.hat=null;rejects(unowned::validate,"Null cosmetic slots rejected");
    }
    private static void wire(){
        var look=new CosmeticsLook("fern_cap","copper_rounds","tidal_cape","pocket_fox");yes(CosmeticsLook.read(look.packet()).equals(look),"Peer appearance round trip");
        yes(CosmeticsLook.read(CosmeticsLook.EMPTY.packet()).equals(CosmeticsLook.EMPTY),"Empty appearance clears a peer");
        JsonObject other=look.packet();other.addProperty("uuid",UUID.randomUUID().toString());rejects(()->CosmeticsLook.read(other),"Peer cannot choose another identity");
        JsonObject wallet=look.packet();wallet.addProperty("balance",999999);rejects(()->CosmeticsLook.read(wallet),"Peer cannot send wallet claims");
        JsonObject owned=look.packet();owned.add("owned",new JsonArray());rejects(()->CosmeticsLook.read(owned),"Peer cannot grant ownership");
        for(String value:java.util.List.of("http://example/model","../../file","pocket_fox","other_mod:hat","x".repeat(1000))){JsonObject data=look.packet();data.getAsJsonObject("equipped").addProperty("hat",value);rejects(()->CosmeticsLook.read(data),"Unknown/wrong-slot appearance rejected");}
        JsonObject bad=look.packet();bad.addProperty("v",1.5);rejects(()->CosmeticsLook.read(bad),"Fractional protocol rejected");JsonObject typed=look.packet();typed.getAsJsonObject("equipped").addProperty("pet",true);rejects(()->CosmeticsLook.read(typed),"Non-string item rejected");
        CosmeticsState local=new CosmeticsState();CosmeticsLook.read(look.packet());yes(local.owned.isEmpty()&&local.receipts.isEmpty(),"Reading appearance never mutates ownership");
    }
    private static void following(){
        CosmeticFollower f=new CosmeticFollower();f.advance(0,64,0,.05);yes(f.initialized&&f.x==0&&f.y==64,"Follower initializes without flying in from origin");
        double prior=0;for(int i=0;i<100;i++){f.advance(2,64,0,.05);yes(f.x>=prior&&f.x<=2,"Correlated following does not overshoot");prior=f.x;}
        yes(Math.abs(f.x-2)<1e-8,"Follower settles on its target");double stable=f.x;f.advance(Double.NaN,64,0,.05);yes(f.x==stable&&Double.isFinite(f.x),"Invalid target ignored");f.advance(50,80,50,.05);yes(f.x==50&&f.previousX==50&&f.y==80,"Teleport snaps both interpolation endpoints");yes(f.ix(.5)==50,"Teleport interpolation stays bounded");
        f.advance(51,80,50,1000000);yes(f.x>50&&f.x<51,"Elapsed time is bounded");
    }
    private static long hash(java.util.List<CosmeticMesh.Quad> mesh){long h=1;for(var q:mesh){h=31*h+q.color;for(int v=0;v<4;v++)for(int a=0;a<3;a++)h=31*h+Float.floatToIntBits(q.coordinate(v,a));}return h;}
    private static void meshes(Path dir)throws Exception{
        Files.createDirectories(dir);BufferedImage gallery=new BufferedImage(1120,1220,BufferedImage.TYPE_INT_RGB);Graphics2D g=gallery.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int index=0;
        for(var item:CosmeticCatalog.ITEMS){
            var mesh=CosmeticMesh.build(item.id(),1.5,.3);yes(!mesh.isEmpty()&&mesh.size()<1000,"Bounded non-placeholder model "+item.id());
            for(var q:mesh)for(int v=0;v<4;v++)for(int axis=0;axis<3;axis++){float coordinate=q.coordinate(v,axis);if(!Float.isFinite(coordinate)||Math.abs(coordinate)>2)throw new AssertionError("Invalid cosmetic vertex");}checks++;
            yes(hash(mesh)==hash(CosmeticMesh.build(item.id(),1.5,.3)),"Animation deterministic "+item.id());
            if(item.slot()==CosmeticCatalog.Slot.PET||item.slot()==CosmeticCatalog.Slot.CAPE)yes(hash(mesh)!=hash(CosmeticMesh.build(item.id(),2.2,.3)),"Pet/cape genuinely animates "+item.id());
            CosmeticsLook look=switch(item.slot()){case HAT->new CosmeticsLook(item.id(),"","","");case GLASSES->new CosmeticsLook("",item.id(),"","");case CAPE->new CosmeticsLook("","",item.id(),"");case PET->new CosmeticsLook("","","",item.id());};
            boolean pet=item.slot()==CosmeticCatalog.Slot.PET;double x=index%4*280,y=index/4*305;CosmeticPreview.draw(g,x,y,280,270,pet?mesh:CosmeticMesh.mannequin(look,1.5),item.slot()==CosmeticCatalog.Slot.CAPE?Math.PI+.35:-.35,pet);g.setColor(new Color(0x2e4852));g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,15));g.drawString(item.name(),(float)x+15,(float)y+289);index++;
        }
        g.dispose();ImageIO.write(gallery,"png",dir.resolve("cosmetics-gallery.png").toFile());yes(Files.size(dir.resolve("cosmetics-gallery.png"))>10000,"3D catalogue gallery created");
        yes(CosmeticMesh.build("unknown",0,0).isEmpty(),"Unknown geometry is never loaded");rejects(()->CosmeticMesh.build("pocket_fox",Double.NaN,0),"NaN animation rejected");
    }
    private static void saves(Path dir)throws Exception{
        Path file=dir.resolve("wardrobe-"+UUID.randomUUID()+".json");LocalSaveFile<Saved> disk=new LocalSaveFile<>(file,Saved.class,Saved::new,Saved::validate);Saved s=disk.load();s.wallet.balance=10000;yes(CosmeticPurchases.buy(s.cosmetics,s.wallet,"pocket_fox",1800000000000L,true),"Saved compound purchase");yes(disk.save(s),"Purchase inventory and wallet saved together");var next=new LocalSaveFile<>(file,Saved.class,Saved::new,Saved::validate).load();yes(next.wallet.balance==7800&&next.cosmetics.pet.equals("pocket_fox")&&next.cosmetics.receipts.size()==1,"Reload preserves exact purchase and balance");
        s.cosmetics.hat="circuit_crown";yes(!disk.save(s),"Invalid equip cannot replace save");var kept=new LocalSaveFile<>(file,Saved.class,Saved::new,Saved::validate).load();yes(kept.wallet.balance==7800&&kept.cosmetics.hat.isEmpty(),"Failed save preserves prior wardrobe");
    }
}
