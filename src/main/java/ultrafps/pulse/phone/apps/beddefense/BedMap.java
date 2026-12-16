package ultrafps.pulse.phone.apps.beddefense;

import java.util.*;

public final class BedMap {
    public final int[] terrain=new int[BedCatalog.CELLS];
    public final int[] spawns;
    public final int bed,iron,gold,diamond,emerald,shop,upgradeShop;
    public BedMap(int id){
        int bx=id==2?12:8,bz=8;bed=at(bx,bz);iron=at(bx-1,bz+1);gold=at(bx+1,bz+1);diamond=at(bx-2,bz-2);emerald=at(bx+2,bz-2);shop=at(bx-1,bz+2);upgradeShop=at(bx+1,bz+2);
        ArrayList<Integer> spawn=new ArrayList<>();
        for(int z=0;z<17;z++)for(int x=0;x<17;x++){
            double r=Math.hypot(x-8,z-8);boolean land=switch(id){
                case 0->x>=3&&x<=13&&z>=3&&z<=13||z==8&&x<=3;
                case 1->x>=3&&x<=13&&z>=3&&z<=13||x==8||z==8;
                case 2->x>=9&&x<=15&&z>=3&&z<=13||x>=1&&x<=6&&z>=4&&z<=12||z==8&&x>=5&&x<=10;
                case 3->x>=2&&x<=14&&z>=2&&z<=14||x==8||z==8;
                case 4->r<=2.7||r>=4&&r<=8||Math.abs(x-8)<=1||Math.abs(z-8)<=1;
                case 5->x>=2&&x<=14&&z>=3&&z<=13||z==8||x==8;
                default->r<4.8||((x-2)*(x-2)+(z-3)*(z-3)<7)||((x-14)*(x-14)+(z-13)*(z-13)<7)||Math.abs(x-z)<=1||Math.abs(x+z-16)<=1;
            };terrain[at(x,z)]=land?1:0;
        }
        if(id==0){spawn.add(at(0,8));}
        else if(id==2){spawn.add(at(1,7));spawn.add(at(1,9));}
        else if(id==6){spawn.add(at(2,3));spawn.add(at(14,13));spawn.add(at(0,16));spawn.add(at(16,0));}
        else{spawn.add(at(0,8));spawn.add(at(16,8));spawn.add(at(8,0));spawn.add(at(8,16));}
        if(id==4){spawn.clear();for(int[] p:new int[][]{{1,8},{15,8},{8,1},{8,15},{3,3},{13,13},{3,13},{13,3}})spawn.add(at(p[0],p[1]));}
        if(id==5)for(int[] p:new int[][]{{4,5},{12,5},{4,11},{12,11},{8,12}})terrain[at(p[0],p[1])]=3;
        for(int tile:spawn)terrain[tile]=1;for(int tile:new int[]{bed,iron,gold,diamond,emerald,shop,upgradeShop})terrain[tile]=1;
        spawns=spawn.stream().mapToInt(Integer::intValue).toArray();
    }
    public static int at(int x,int z){return z*17+x;}
    public static int x(int at){return at%17;}
    public static int z(int at){return at/17;}
    public boolean fixed(int at){if(at==bed||at==iron||at==gold||at==diamond||at==emerald||at==shop||at==upgradeShop)return true;for(int s:spawns)if(at==s)return true;return false;}
    public static double distance(int a,int b){return Math.hypot(x(a)-x(b),z(a)-z(b));}
}
