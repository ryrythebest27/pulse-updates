package ultrafps.pulse.cosmetics;

import java.util.*;

/** Saved per Minecraft account as part of the atomic phone game save. */
public final class CosmeticsState {
    public static final class Receipt {public String item,receipt;public long price,at;public Receipt(){}Receipt(CosmeticCatalog.Item item,long at){this.item=item.id();price=item.price();this.at=at;receipt=UUID.randomUUID().toString();}}
    public HashSet<String> owned=new HashSet<>();
    public ArrayList<Receipt> receipts=new ArrayList<>();
    public String hat="",glasses="",cape="",pet="";
    public boolean showOwn=true,showFriends=true,showPets=true,animations=true;
    /** Missing older saves retain their previous hide/share preference until explicitly changed. */
    public Boolean shareOwn;
    public Boolean sharePet;
    public int petSide=1;
    public boolean own(String id){return owned.contains(id);}
    public String equipped(CosmeticCatalog.Slot slot){return switch(slot){case HAT->hat;case GLASSES->glasses;case CAPE->cape;case PET->pet;};}
    public boolean equip(CosmeticCatalog.Slot slot,String id){
        if(!CosmeticCatalog.valid(slot,id)||!id.isEmpty()&&!owned.contains(id))return false;
        switch(slot){case HAT->hat=id;case GLASSES->glasses=id;case CAPE->cape=id;case PET->pet=id;}return true;
    }
    /** Must be invoked in the same transaction that subtracts the item's catalog price. */
    public boolean purchase(String id,long at){var item=CosmeticCatalog.find(id);if(item==null||owned.contains(id)||at<0||at>4102444800000L)return false;owned.add(id);receipts.add(new Receipt(item,at));return true;}
    public CosmeticsLook look(){return new CosmeticsLook(hat,glasses,cape,showPets?pet:"");}
    public boolean sharing(){return shareOwn==null?showOwn:shareOwn;}
    public CosmeticsLook sharedLook(){return !sharing()?CosmeticsLook.EMPTY:new CosmeticsLook(hat,glasses,cape,(sharePet==null?showPets:sharePet)?pet:"");}
    public void showLocally(boolean value){if(shareOwn==null)shareOwn=sharing();showOwn=value;}
    public void showPetsLocally(boolean value){if(sharePet==null)sharePet=showPets;showPets=value;}
    public void share(boolean value){shareOwn=value;sharePet=value;}
    public void validate(){
        if(owned==null||receipts==null||owned.size()>CosmeticCatalog.ITEMS.size()||receipts.size()>CosmeticCatalog.ITEMS.size()||petSide!=1&&petSide!=-1)throw new IllegalArgumentException("Invalid cosmetic save");
        Set<String> items=new HashSet<>(),ids=new HashSet<>();
        for(Receipt receipt:receipts){var item=receipt==null?null:CosmeticCatalog.find(receipt.item);if(item==null||receipt.price!=item.price()||receipt.at<0||receipt.at>4102444800000L||receipt.receipt==null||!receipt.receipt.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")||!ids.add(receipt.receipt)||!items.add(receipt.item))throw new IllegalArgumentException("Invalid cosmetic receipt");}
        if(!items.equals(owned))throw new IllegalArgumentException("Cosmetic ownership lacks a receipt");
        for(var slot:CosmeticCatalog.Slot.values())if(!CosmeticCatalog.valid(slot,equipped(slot))||!equipped(slot).isEmpty()&&!owned.contains(equipped(slot)))throw new IllegalArgumentException("Invalid equipped cosmetic");
    }
}
