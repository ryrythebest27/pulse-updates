package ultrafps.pulse.cosmetics;

import com.google.gson.*;
import java.util.*;

/** Appearance data only. A peer never grants ownership or edits another user's wallet. */
public record CosmeticsLook(String hat,String glasses,String cape,String pet) {
    public static final CosmeticsLook EMPTY=new CosmeticsLook("","","","");
    public CosmeticsLook {String[] ids={hat,glasses,cape,pet};var slots=CosmeticCatalog.Slot.values();for(int i=0;i<4;i++)if(!CosmeticCatalog.valid(slots[i],ids[i]))throw new IllegalArgumentException("Unknown cosmetic appearance");}
    public String in(CosmeticCatalog.Slot slot){return switch(slot){case HAT->hat;case GLASSES->glasses;case CAPE->cape;case PET->pet;};}
    public JsonObject packet(){JsonObject data=new JsonObject();data.addProperty("v",1);data.addProperty("type","look");JsonObject equipped=new JsonObject();equipped.addProperty("hat",hat);equipped.addProperty("glasses",glasses);equipped.addProperty("cape",cape);equipped.addProperty("pet",pet);data.add("equipped",equipped);return data;}
    public static CosmeticsLook read(JsonObject data){
        if(data==null||data.toString().length()>800||!data.keySet().equals(Set.of("v","type","equipped"))||!data.get("v").isJsonPrimitive()||!data.get("v").getAsJsonPrimitive().isNumber()||!data.get("v").getAsString().equals("1")||!text(data,"type").equals("look")||!data.get("equipped").isJsonObject())throw new IllegalArgumentException("Invalid cosmetic message");
        JsonObject e=data.getAsJsonObject("equipped");if(!e.keySet().equals(Set.of("hat","glasses","cape","pet")))throw new IllegalArgumentException("Invalid cosmetic slots");return new CosmeticsLook(text(e,"hat"),text(e,"glasses"),text(e,"cape"),text(e,"pet"));
    }
    private static String text(JsonObject o,String key){JsonElement e=o.get(key);if(e==null||!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isString()||e.getAsString().length()>40)throw new IllegalArgumentException("Invalid cosmetic text");return e.getAsString();}
}
