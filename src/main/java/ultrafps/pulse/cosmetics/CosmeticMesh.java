package ultrafps.pulse.cosmetics;

import java.util.*;

/** Original finite voxel geometry shared by the phone previews and Minecraft renderer. Y points up. */
public final class CosmeticMesh {
    public static final class Quad {
        private final float[] xyz;
        public final int color;
        Quad(float[] xyz,int color){this.xyz=xyz;this.color=color;}
        public float coordinate(int vertex,int axis){return xyz[vertex*3+axis];}
    }
    private static final int[][] FACES={{0,3,2,1},{4,5,6,7},{0,1,5,4},{1,2,6,5},{2,3,7,6},{3,0,4,7}};
    private final ArrayList<Quad> quads=new ArrayList<>();
    private CosmeticMesh(){}
    public static List<Quad> build(String id,double seconds,double walking){
        var item=CosmeticCatalog.find(id);if(item==null)return List.of();
        if(!Double.isFinite(seconds)||!Double.isFinite(walking))throw new IllegalArgumentException("Invalid cosmetic animation time");
        CosmeticMesh m=new CosmeticMesh();double t=seconds%3600,w=Math.clamp(walking,0,1);
        switch(item.slot()){case HAT->m.hat(id,t,w);case GLASSES->m.glasses(id,t);case CAPE->m.cape(id,t,w);case PET->m.pet(id,t,w);}
        return List.copyOf(m.quads);
    }
    public static List<Quad> mannequin(CosmeticsLook look,double seconds){
        CosmeticMesh m=new CosmeticMesh();
        for(int side:new int[]{-1,1}){m.box(side*.13,0,0,.21,.66,.22,0x566e8c);m.box(side*.13,0,-.035,.22,.1,.31,0x465764);m.box(side*.36,.72,0,.18,.63,.2,0xe1bd99);m.box(side*.36,1.15,0,.2,.25,.22,0x85b6ad);}
        m.box(0,.67,0,.5,.74,.25,0x85b6ad);m.box(0,1.42,0,.5,.5,.5,0xe1bd99);m.box(0,1.82,0,.51,.1,.51,0x6c5b50);for(int side:new int[]{-1,1})m.box(side*.1,1.68,-.256,.05,.06,.012,0x4b6472);
        for(var slot:CosmeticCatalog.Slot.values()){double tx=slot==CosmeticCatalog.Slot.PET?.7:0,ty=slot==CosmeticCatalog.Slot.HAT||slot==CosmeticCatalog.Slot.GLASSES||slot==CosmeticCatalog.Slot.CAPE?1.42:0,tz=slot==CosmeticCatalog.Slot.PET?.15:0;
            for(Quad q:build(look.in(slot),seconds,0)){float[] points=new float[12];for(int i=0;i<4;i++){points[i*3]=(float)(q.coordinate(i,0)+tx);points[i*3+1]=(float)(q.coordinate(i,1)+ty);points[i*3+2]=(float)(q.coordinate(i,2)+tz);}m.quads.add(new Quad(points,q.color));}
        }return List.copyOf(m.quads);
    }
    private void box(double x,double y,double z,double w,double h,double d,int rgb){box(x,y,z,w,h,d,rgb,0,0);}
    private void box(double x,double y,double z,double w,double h,double d,int rgb,double yaw,double tilt){
        float[][] points=new float[8][3];double sy=Math.sin(yaw),cy=Math.cos(yaw),sx=Math.sin(tilt),cx=Math.cos(tilt);
        double[][] local={{-.5,0,-.5},{.5,0,-.5},{.5,0,.5},{-.5,0,.5},{-.5,1,-.5},{.5,1,-.5},{.5,1,.5},{-.5,1,.5}};
        for(int i=0;i<8;i++){double xx=local[i][0]*w,yy=local[i][1]*h,zz=local[i][2]*d;double ry=yy*cx-zz*sx,rz=yy*sx+zz*cx;points[i][0]=(float)(x+xx*cy-rz*sy);points[i][1]=(float)(y+ry);points[i][2]=(float)(z+xx*sy+rz*cy);}
        for(int face=0;face<6;face++){float[] out=new float[12];for(int v=0;v<4;v++)System.arraycopy(points[FACES[face][v]],0,out,v*3,3);quads.add(new Quad(out,shade(rgb,face==1?1:face==0?.62:face==2||face==4?.86:.73)));}
    }
    private static int shade(int rgb,double factor){return 0xff000000|(int)(((rgb>>16)&255)*factor)<<16|(int)(((rgb>>8)&255)*factor)<<8|(int)((rgb&255)*factor);}
    private void hat(String id,double t,double walking){
        switch(id){
            case "fern_cap"->{box(0,.51,0,.58,.07,.58,0x527b6e);box(0,.58,0,.48,.17,.46,0x78a78c);box(0,.6,-.3,.56,.04,.25,0x5f8f78);box(0,.64,-.238,.47,.045,.015,0xc8cda8);for(int i=0;i<5;i++)box(-.22-i*.011,.71+i*.052,.02,.035,.07,.075, i%2==0?0xf0dfba:0xb9c8a9,Math.sin(t*1.8)*.08,Math.sin(t*2+i*.4)*(.03+walking*.04));}
            case "circuit_crown"->{box(0,.53,0,.59,.1,.59,0xc39958);for(int i=0;i<5;i++){double x=(i-2)*.115;box(x,.63,-.26,.067,.12+(i%2==0?.07:0),.07,0xe2c783);box(x,.75+(i%2==0?.07:0),-.26,.06,.045,.065,0xd56c73);}box(0,.57,-.307,.1,.09,.025,0xe37574);double pulse=.035+.012*Math.sin(t*3);box(0,.59,-.325,pulse,pulse,.012,0xffe0ce);}
            case "cloud_bucket"->{box(0,.52,0,.65,.05,.65,0x719bb9);box(0,.57,0,.48,.23,.48,0x99c3da);box(0,.66,0,.49,.045,.49,0xc6e1df);for(int i=0;i<5;i++){double x=(i-2)*.1;box(x,.64+(i%2)*.025,-.265,.12,.065,.055,0xe8eddf);}box(.13,.75,.2,.08,.08,.08,0xd5e8e4);}
            case "meadow_bloom"->{box(0,.53,0,.56,.055,.56,0x70967a);for(int i=0;i<8;i++){double a=i*Math.PI/4,x=Math.cos(a)*.25,z=Math.sin(a)*.25;box(x,.58,z,.04,.15,.04,0x7da581);int color=i%2==0?0xe4b4c5:0xf1d798;box(x,.72,z,.16,.045,.06,color);box(x,.72,z,.06,.045,.16,color);box(x,.768,z,.05,.02,.05,0xd7a469);}double a=t*.7;box(Math.cos(a)*.38,.85+Math.sin(t*2)*.025,Math.sin(a)*.38,.07,.055,.1,0xe9cb7f);box(Math.cos(a)*.38,.89,Math.sin(a)*.38,.13,.015,.025,0xe4e9dc);}
        }
    }
    private void glasses(String id,double t){
        int frame=id.equals("copper_rounds")?0xc69a6c:id.equals("sunset_shades")?0xe0ab95:id.equals("starlight_specs")?0xb9a2d8:0x659c9c;
        if(id.equals("circuit_visor")){box(0,.22,-.286,.56,.17,.04,frame);box(0,.245,-.316,.49,.11,.02,0x304f62);for(int i=0;i<8;i++)box((i-3.5)*.055,.285,-.331,.026,.02+.035*(.5+.5*Math.sin(t*2-i*.7)),.008,0x9fdfbd);}
        else for(int side:new int[]{-1,1}){
            double x=side*.145;int lens=id.equals("sunset_shades")?0x865f6c:id.equals("starlight_specs")?0x655f90:0x4d7488;
            box(x,.22,-.288,.25,.19,.035,frame);box(x,.245,-.313,.19,.135,.018,lens);
            if(id.equals("starlight_specs")){box(x,.19,-.3,.065,.27,.045,frame);box(x,.265,-.3,.29,.055,.045,frame);box(x,.245,-.328,.1,.11,.01,lens);}
            box(x-.045,.325,-.327,.055,.02,.009,0xe5e8dc);box(side*.267,.29,-.1,.025,.035,.39,frame);
        }
        box(0,.29,-.29,.075,.027,.038,frame);if(id.equals("circuit_visor"))for(int side:new int[]{-1,1})box(side*.272,.29,-.1,.03,.035,.39,frame);
    }
    private void cape(String id,double t,double walking){
        int base=id.equals("sunrise_cape")?0xc77e85:id.equals("tidal_cape")?0x6b9fae:id.equals("moss_cape")?0x7b9b76:0x786b9c;
        for(int i=0;i<12;i++){
            double y=-.05-i*.073,z=.17+i*.006+Math.sin(t*2-i*.45)*.013*(i/11.0)+walking*.13*(i/11.0);int color=base;
            if(i==0||i==11)color=id.equals("orbit_cape")?0xbab3d9:0xdcc5aa;
            if(id.equals("sunrise_cape")&&i>7)color=new int[]{0xe4a09a,0xe6b5a0,0xe4c6aa,0xf0dbba}[i-8];
            box(0,y-.073,z,.62,.074,.027,color,0,Math.cos(t*2-i*.45)*.03*(i/11.0));
            if(id.equals("tidal_cape"))for(int j=0;j<5;j++)box((j-2)*.105,y-.04+.012*Math.sin(j+i+t),z+.019,.065,.012,.007,0xb1d5d1);
            if(id.equals("moss_cape")&&i%3==0)for(int side:new int[]{-1,1})box(side*.19,y-.05,z+.02,.055,.02,.007,0xd7c58c,side*.5,0);
            if(id.equals("orbit_cape")&&(i==3||i==6||i==8))box(i%2==0?-.18:.15,y-.035,z+.02,.035,.035,.008,0xd5d4d9);
            if(i>=3&&i<=6){double xx=(i-4.5)*.095;box(xx,y-.027,z+.023,.06,.024,.008,id.equals("sunrise_cape")?0xf5e1c8:id.equals("moss_cape")?0xcbd5aa:0xd4ddd3);}
        }
        box(0,-.045,.17,.36,.07,.04,0xd7c6aa);
    }
    private void pet(String id,double t,double walking){
        switch(id){
            case "pocket_fox"->{for(int side:new int[]{-1,1})for(int front:new int[]{-1,1})box(side*.095,.02+Math.sin(t*7+side+front)*.025*walking,front*.12,.075,.13,.075,0x725e56);box(0,.14,0,.29,.2,.38,0xc98d62);box(0,.29,-.15,.28,.23,.25,0xe1aa76);box(0,.3,-.29,.2,.1,.1,0xeee0c0);box(0,.35,-.35,.055,.04,.025,0x4e525b);for(int side:new int[]{-1,1}){box(side*.09,.5,-.15,.075,.12,.08,0x66575c);box(side*.075,.425,-.28,.035,.045,.02,0x394951);}box(0,.285,0,.32,.045,.3,0x7eaea3);for(int i=0;i<4;i++)box(Math.sin(t*2.7)*.035*i,.21+i*.018,.22+i*.065,.09,.09,.11,i==3?0xefe0bf:0xd49869,Math.sin(t*2.7)*.2,0);}
            case "honey_drone"->{double bob=Math.sin(t*3)*.035;box(0,.17+bob,0,.3,.24,.37,0xdfbd6d);for(int i=0;i<2;i++)box(0,.175+bob,(i-.5)*.13,.309,.24,.055,0x665e58);for(int side:new int[]{-1,1}){box(side*.22,.36+bob,0,.25,.025,.18,0xd9e5e1,0,side*Math.sin(t*16)*.6);box(side*.075,.29+bob,-.195,.045,.055,.02,0x3f4d56);box(side*.08,.41+bob,-.12,.02,.12,.02,0x746756);}box(.17,.16+bob,.09,.095,.13,.15,0xa08565);box(.17,.28+bob,.09,.1,.025,.16,0xe1c8a0);}
            case "moss_golem"->{for(int side:new int[]{-1,1}){box(side*.095,.01,0,.13,.15,.14,0x83928e);box(side*.22,.19+Math.sin(t*3+side)*.015,0,.09,.23,.1,0x9cac9d);}box(0,.16,0,.31,.28,.19,0xaeb7a3);box(0,.44,0,.25,.2,.23,0xc4c4ad);for(int side:new int[]{-1,1})box(side*.065,.54,-.122,.036,.045,.015,0x657e75);box(0,.29,-.108,.08,.075,.02,0xd77e7e);box(-.08,.42,-.105,.055,.1,.018,0x88ab82);box(.06,.62,.02,.11,.05,.1,0x8fae86);}
            case "prism_wisp"->{double bob=Math.sin(t*2)*.045;box(0,.15+bob,0,.2,.29,.2,0x90c9ca,Math.PI/4,0);box(0,.21+bob,0,.3,.15,.3,0xb3dfd7,Math.PI/4,0);box(0,.275+bob,-.18,.07,.06,.025,0x547e8d);for(int i=0;i<5;i++){double a=t*.9+i*Math.PI*2/5;box(Math.cos(a)*.3,.28+bob+Math.sin(a*2)*.07,Math.sin(a)*.3,.055,.065,.055,i%2==0?0xd5cae8:0xe3d6a5,a,0);}}
        }
    }
}
