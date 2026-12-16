package ultrafps.pulse.cosmetics;

import ultrafps.pulse.phone.apps.WalletState;

/** Pure purchase operation; callers persist both objects in one PhoneGameStore transaction. */
public final class CosmeticPurchases {
    private CosmeticPurchases(){}
    public static boolean buy(CosmeticsState cosmetics,WalletState wallet,String id,long at,boolean equip){
        var item=CosmeticCatalog.find(id);
        if(item==null||cosmetics==null||wallet==null||cosmetics.own(id)||wallet.balance<item.price()||at<0||at>4102444800000L)return false;
        if(!cosmetics.purchase(id,at))return false;
        wallet.balance-=item.price();wallet.log("Cosmetic · "+item.name(),-item.price());
        if(equip)cosmetics.equip(item.slot(),id);return true;
    }
}
