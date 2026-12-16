package ultrafps.pulse.phone.apps.beddefense;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/** Instanced original voxel meshes, projected from 3D and depth-sorted into the phone canvas. */
public final class BedArt {
    private static final double[][] VERTICES={{-.5,0,-.5},{.5,0,-.5},{.5,0,.5},{-.5,0,.5},{-.5,1,-.5},{.5,1,-.5},{.5,1,.5},{-.5,1,.5}};
    private static final int[][] QUADS={{4,5,6,7},{0,4,7,3},{1,2,6,5},{0,1,5,4},{3,7,6,2}};
    private static final class Face {final Path2D.Double shape=new Path2D.Double();double depth;Color color;int tile;}
    private final ArrayList<Face> pool=new ArrayList<>(),faces=new ArrayList<>();
    private final ArrayList<Shape> hitShapes=new ArrayList<>();private final ArrayList<Integer> hitTiles=new ArrayList<>();
    private int used;
    private double yaw,scale,cx,cy,cos,sin;
    private final double[] px=new double[8],py=new double[8],depths=new double[8];
    private Point2D.Double project(double x,double y,double z){double dx=x-8,dz=z-8;return new Point2D.Double(cx+(dx*cos-dz*sin)*scale,cy+(dx*sin+dz*cos)*scale*.48-y*scale*.9);}
    private Face face(){if(used==pool.size())pool.add(new Face());Face f=pool.get(used++);f.shape.reset();faces.add(f);return f;}
    private static Color shade(int rgb,double factor,int alpha){return new Color(Math.clamp((int)(((rgb>>16)&255)*factor),0,255),Math.clamp((int)(((rgb>>8)&255)*factor),0,255),Math.clamp((int)((rgb&255)*factor),0,255),alpha);}
    private void cube(double x,double y,double z,double w,double h,double d,int rgb,int tile){cube(x,y,z,w,h,d,rgb,255,tile);}
    private void cube(double x,double y,double z,double w,double h,double d,int rgb,int alpha,int tile){
        for(int i=0;i<8;i++){double xx=x+VERTICES[i][0]*w,yy=y+VERTICES[i][1]*h,zz=z+VERTICES[i][2]*d;var p=project(xx,yy,zz);px[i]=p.x;py[i]=p.y;depths[i]=(xx-8)*sin+(zz-8)*cos+yy*.53;}
        for(int q=0;q<5;q++){
            if(q==1&&sin>=0||q==2&&sin<0||q==3&&cos>=0||q==4&&cos<0)continue;
            Face f=face();int[] vertices=QUADS[q];f.depth=0;f.tile=tile;
            for(int j=0;j<4;j++){int at=vertices[j];if(j==0)f.shape.moveTo(px[at],py[at]);else f.shape.lineTo(px[at],py[at]);f.depth+=depths[at]/4;}f.shape.closePath();f.color=shade(rgb,q==0?1.1:q==1||q==2?.72:.87,alpha);
        }
    }
    public int pick(double x,double y){for(int i=hitShapes.size()-1;i>=0;i--)if(hitShapes.get(i).contains(x,y))return hitTiles.get(i);return -1;}
    public void render(Graphics2D source,BedRun run,double x,double y,double width,double height,double yaw,double zoom,double panX,double panY,int selected,int hovered,int tool,int kind,double time){
        Graphics2D g=(Graphics2D)source.create();g.clip(new Rectangle2D.Double(x,y,width,height));g.setPaint(new GradientPaint(0,(float)y,new Color(run.mapId==5?0x493d53:0x668ca0),0,(float)(y+height),new Color(run.mapId==5?0x9e766b:0xc8d7c5)));g.fill(new Rectangle2D.Double(x,y,width,height));
        this.yaw=yaw;cos=Math.cos(yaw);sin=Math.sin(yaw);scale=width/24*zoom;cx=x+width/2+panX;cy=y+height*.52+panY;used=0;faces.clear();hitShapes.clear();hitTiles.clear();
        BedMap map=run.map();
        for(int tile=0;tile<289;tile++)if(map.terrain[tile]!=0||run.bridges[tile]){
            int tx=BedMap.x(tile),tz=BedMap.z(tile),color=map.terrain[tile]==3?0xe28a59:run.bridges[tile]?0x9f805a:run.mapId==5?0x856269:run.mapId==6?0xb5b5a1:0x80a578;
            double cliff=run.graphics==0?.45:.45+((tx*13+tz*7)%5)*.1;cube(tx,-cliff,tz,1,cliff,1,run.mapId==5?0x6d5262:0x8e8574,tile);cube(tx,0,tz,.99,.15,.99,color,tile);
            if(run.graphics>0&&(tx*17+tz*13)%13==0&&!map.fixed(tile)&&run.height(tile)==0&&run.towers[tile]==null)cube(tx+.15,.16,tz-.15,.08,.15,.08,0xb2c68c,tile);
            var stack=run.blocks[tile];if(stack!=null)for(int level=0;level<stack.layers.size();level++){var b=stack.layers.get(level);int colorB=BedCatalog.BLOCKS[b.type].color();cube(tx,.16+level*.65,tz,.94,.64,.94,colorB,b.type==3?145:255,tile);if(b.hp<b.max*.6&&run.graphics>0)cube(tx-.1,.5+level*.65,tz+.48,.08,.3,.01,0x625d60,tile);}
            var trap=run.traps[tile];if(trap!=null){int c=trap.uses>0?BedCatalog.TRAPS[trap.type].color():0x7c7b80;cube(tx,.17,tz,.72,.06,.72,c,tile);if(trap.type==2||trap.type==3)cube(tx,.23,tz,.35,.16,.35,0x9b826a,tile);if(trap.type==0)for(int a=0;a<3;a++)cube(tx+(a-1)*.25,.24,tz,.04,.025,.8,c,tile);}
            if(run.towers[tile]!=null)tower(run.towers[tile],run,time);
        }
        generator(map.iron,0,run.generators[0]);generator(map.gold,1,run.generators[1]);generator(map.diamond,2,run.generators[2]);generator(map.emerald,3,run.generators[3]);
        double bx=BedMap.x(map.bed),bz=BedMap.z(map.bed);int[] sheets={0xdd8391,0x7fb8bd,0xd2b06e,0xa694d7};cube(bx,.2,bz,.85,.22,1.25,0x896c55,map.bed);cube(bx,.42,bz+.12,.86,.18,.95,sheets[run.bedStyle%4],map.bed);cube(bx,.42,bz-.44,.86,.2,.32,0xece9db,map.bed);cube(bx-.32,.05,bz-.5,.15,.22,.15,0x765e50,map.bed);cube(bx+.32,.05,bz+.5,.15,.22,.15,0x765e50,map.bed);
        shop(map.shop,0xd89c7c);shop(map.upgradeShop,0x8eb9d3);
        if(hovered>=0&&tool>0){boolean valid=placement(run,hovered,tool,kind);cube(BedMap.x(hovered),.18+run.height(hovered)*.65,BedMap.z(hovered),.9,tool==2?1.4:tool==1?.64:.12,.9,valid?0x8be4ad:0xed8d93,95,-1);}
        for(var enemy:run.enemies)if(enemy.hp>0)enemy(enemy,time);
        for(var golem:run.golems)if(golem.hp>0){cube(golem.x,.2,golem.z,.6,.8,.4,0xc5ccb8,-1);cube(golem.x,1,golem.z,.38,.36,.38,0xd8d6bd,-1);cube(golem.x-.42,.55,golem.z,.22,.75,.24,0xbac4ae,-1);cube(golem.x+.42,.55,golem.z,.22,.75,.24,0xbac4ae,-1);}
        for(var p:run.projectiles){double size=p.type==3||p.type==5||p.type==9?.22:.08;cube(p.x,p.y,p.z,size,size,size,BedCatalog.TOWERS[p.type].color(),-1);if(p.type==6||p.type==10){Point2D.Double a=project(BedMap.x(p.source),1.5+run.height(p.source)*.65,BedMap.z(p.source)),b=project(p.x,p.y,p.z);g.setColor(new Color(p.type==6?0x9eddf3:0x8ae9c3));g.setStroke(new BasicStroke(p.type==10?2:1));g.draw(new Line2D.Double(a,b));}}
        faces.sort(Comparator.comparingDouble(f->f.depth));for(Face f:faces){g.setColor(f.color);g.fill(f.shape);if(f.tile>=0){hitShapes.add(f.shape);hitTiles.add(f.tile);}}
        if(selected>=0&&run.towers[selected]!=null)circle(g,BedMap.x(selected),BedMap.z(selected),run.towerRange(run.towers[selected]),new Color(0x227bc9c1,true));
        if(hovered>=0){boolean valid=tool==0||placement(run,hovered,tool,kind);Color color=new Color(valid?0x668be4ad:0x88ed8d93,true);outlineTile(g,hovered,color);}
        if(selected>=0)outlineTile(g,selected,new Color(0xfff0d38a,true));
        for(var enemy:run.enemies)if(enemy.hp>0&&(run.graphics>0||BedCatalog.ENEMIES[enemy.type].boss())){var p=project(enemy.x,BedCatalog.ENEMIES[enemy.type].fly()?2.5:1.6,enemy.z);double w=BedCatalog.ENEMIES[enemy.type].boss()?22:12;g.setColor(new Color(0x90646a));g.fill(new Rectangle2D.Double(p.x-w/2,p.y,w,2));g.setColor(new Color(0xb0d291));g.fill(new Rectangle2D.Double(p.x-w/2,p.y,w*Math.max(0,enemy.hp/enemy.max),2));}
        for(var effect:run.effects){var p=project(effect.x,1+(1-effect.life/effect.max),effect.z);if(!effect.text.isEmpty()){g.setColor(new Color(effect.color));g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,8));g.drawString(effect.text,(float)p.x,(float)p.y);}else if(run.graphics>0){g.setColor(new Color((effect.color>>16)&255,(effect.color>>8)&255,effect.color&255,Math.clamp((int)(160*effect.life/effect.max),0,255)));double r=effect.size*scale*(1.2-effect.life/effect.max);g.fill(new Ellipse2D.Double(p.x-r,p.y-r/2,r*2,r));}}
        g.dispose();
    }
    private static boolean placement(BedRun r,int tile,int tool,int kind){if(!r.buildable(tile))return false;return switch(tool){case 1->r.towers[tile]==null&&r.height(tile)<3&&r.canPay(r.blockCost(kind));case 2->r.towers[tile]==null&&r.canPay(r.towerCost(kind))&&r.unlockedXp>=BedCatalog.TOWERS[kind].unlock()&&(!r.challenges[6]||r.allowedTower<0||r.allowedTower==kind);case 3->r.traps[tile]==null&&r.canPay(r.trapCost(kind))&&r.unlockedXp>=kind*20;default->true;};}
    private void generator(int tile,int resource,int level){double x=BedMap.x(tile),z=BedMap.z(tile);cube(x,.16,z,.8,.12,.8,0x737f83,tile);cube(x,.28,z,.46,.15,.46,level==0?0x687782:BedCatalog.MONEY_COLORS[resource],tile);if(level>1)cube(x,.43,z,.18,.1+level*.025,.18,BedCatalog.MONEY_COLORS[resource],tile);}
    private void shop(int tile,int color){double x=BedMap.x(tile),z=BedMap.z(tile);cube(x,.16,z,.9,.5,.55,0xaf8860,tile);for(int s:new int[]{-1,1})cube(x+s*.37,.16,z-.2,.08,1.2,.08,0x98744f,tile);cube(x,1.22,z,.98,.13,.8,0xc9d5bb,tile);for(int i=0;i<3;i++)cube(x+(i-1)*.3,1.36,z,.15,.05,.8,color,tile);}
    private void tower(BedRun.Tower t,BedRun r,double time){double x=BedMap.x(t.tile),z=BedMap.z(t.tile),y=.16+r.height(t.tile)*.65;int color=BedCatalog.TOWERS[t.type].color();if(t.disabled>0)color=0x7b7983;if(r.towerStyle==1)color=blend(color,0xc8a777,.22);if(r.towerStyle==2)color=blend(color,0x91c6c6,.25);
        cube(x,y,z,.85,.25,.85,0x7c858a,t.tile);double h=.35+t.level*.12;cube(x,y+.25,z,.62,h,.62,color,t.tile);y+=h+.25;
        switch(t.type){
            case 0->{cube(x,y,z,.95,.13,.95,0x957556,t.tile);for(int a:new int[]{-1,1})for(int b:new int[]{-1,1})cube(x+a*.36,y+.13,z+b*.36,.17,.22,.17,color,t.tile);cube(x,y+.15,z,.12,.12,.9,0xe7d6a4,t.tile);}
            case 1->{cube(x,y,z,1.15,.13,.12,0xd0b57c,t.tile);cube(x,y+.07,z,.16,.13,1.05,0xc5d0d0,t.tile);}
            case 2->{cube(x,y,z,.72,.6,.72,0x8f9b9f,t.tile);for(int a:new int[]{-1,1})for(int b:new int[]{-1,1})cube(x+a*.17,y+.2,z+b*.17,.13,.13,.78,0x414d59,t.tile);}
            case 3->{cube(x,y,z,.42,.4,.42,0xe48055,t.tile);cube(x,y+.35,z,.23,.3+Math.sin(time*5)*.06,.23,0xf2c777,t.tile);}
            case 4->{cube(x,y,z,.48,.22,.48,0xbce9ed,190,t.tile);cube(x,y+.22,z,.27,.48,.27,0x91d5e4,210,t.tile);cube(x,y+.7,z,.1,.18,.1,0xe2f7e8,t.tile);}
            case 5->{cube(x,y,z,.2,.65,1,0xb28e62,t.tile);cube(x,y+.52,z-.3,.6,.15,.5,0xd78072,t.tile);cube(x,y+.7,z-.3,.35,.1,.35,0xe9d0b0,t.tile);}
            case 6->{for(int i=0;i<3;i++)cube(x,y+i*.22,z,.65-i*.13,.12,.65-i*.13,0xb08ac1,t.tile);cube(x,y+.55,z,.13,.6,.13,0xa3e0ef,t.tile);}
            case 7->{for(int s:new int[]{-1,1})cube(x+s*.36,y,z,.18,.6,.8,0x9faaa3,t.tile);cube(x,y+.6,z,.9,.18,.9,0xc6ccaf,t.tile);}
            case 8->{cube(x,y,z,.7,.75,.7,0xb4e2d8,100,t.tile);cube(x,y+.2,z,.3,.3,.3,0x8fe7c0,t.tile);}
            case 9->{double bob=Math.sin(time*2)*.1;cube(x,y+.2+bob,z,.45,.5,.45,0xe9a5dc,t.tile);cube(x,y+.1+bob,z,.15,.8,.15,0xf1d4df,t.tile);cube(x,y+.3+bob,z,.7,.15,.7,0xc6a9dd,t.tile);}
            case 10->{cube(x,y,z,.65,.55,.65,0x72b8aa,t.tile);cube(x,y+.12,z+.35,.35,.3,.04,0xe9e3b3,t.tile);cube(x,y+.19,z+.39,.12,.14,.03,0x4f757d,t.tile);}
            case 11->{cube(x,y,z,.9,.14,.75,0x9f825f,t.tile);cube(x+.2,y+.14,z,.15,.45,.15,0xcbc8b0,t.tile);cube(x+.2,y+.52,z,.4,.13,.2,0xa5c690,t.tile);}
        }
        for(int i=0;i<t.level;i++)cube(x-.3+i*.15,y-.06,z+.34,.08,.09,.08,0xe8cd8a,t.tile);
        if(t.branch!=0)cube(x-.32,y+.28,z-.32,t.branch==1?.2:.38,t.branch==1?.45:.18,.18,t.branch==1?0xe7bb7b:0x91d5e1,t.tile);
    }
    private void enemy(BedRun.Enemy e,double time){var def=BedCatalog.ENEMIES[e.type];double x=e.x,z=e.z,y=def.fly()?1.6+Math.sin(time*3+e.id)*.2:.18,s=def.boss()?1.35:e.type==1?.55:1;int c=e.freeze>0?0xaadbe8:def.color();if(!e.visible)c=blend(c,0x849caa,.6);
        if(e.type==3){cube(x,y,z,.7,.3,.8,c,-1);cube(x,y+.05,z+.45,.4,.25,.4,0x5d5267,-1);for(int i=0;i<4;i++)for(int side:new int[]{-1,1})cube(x+side*.5,y-.05,z+(i-1.5)*.24,.4,.1,.09,0x625365,-1);return;}
        if(def.fly()){cube(x,y,z,.5,.5,.5,c,-1);for(int side:new int[]{-1,1})cube(x+side*.55,y+.1+Math.sin(time*6)*.12,z,.7,.08,.4,c,-1);return;}
        double stride=Math.sin(e.age*7)*.09;for(int side:new int[]{-1,1})cube(x+side*.15*s,y,z+side*stride,.2*s,.42*s,.22*s,def.player()?0x687e9e:0x5c767e,-1);
        cube(x,y+.42*s,z,.5*s,.55*s,.3*s,c,-1);cube(x,y+.97*s,z,.42*s,.4*s,.42*s,c,-1);
        for(int side:new int[]{-1,1}){cube(x+side*.13*s,y+1.17*s,z+.22*s,.08*s,.07*s,.03*s,e.type==11||e.type==23?0x9be0db:0x354954,-1);cube(x+side*.36*s,y+.48*s,z,.16*s,.48*s,.19*s,c,-1);}
        if(def.player()||def.armor()>.3)cube(x,y+1.3*s,z,.49*s,.15*s,.49*s,def.player()?0xb6ced4:0x9aa7b7,-1);
        if(def.boss())for(int side:new int[]{-1,1})cube(x+side*.32*s,y+1.2*s,z,.13*s,.5*s,.13*s,0x8cb6c2,-1);
        if(def.player())cube(x+.5*s,y+.5*s,z+.12,.08,.6,.08,e.type==13?0xc4d9df:0xc3a36c,-1);
    }
    private static int blend(int a,int b,double f){int r=(int)(((a>>16)&255)*(1-f)+((b>>16)&255)*f),g=(int)(((a>>8)&255)*(1-f)+((b>>8)&255)*f),bl=(int)((a&255)*(1-f)+(b&255)*f);return r<<16|g<<8|bl;}
    private void circle(Graphics2D g,double x,double z,double radius,Color color){Path2D p=new Path2D.Double();for(int i=0;i<=60;i++){double a=i*Math.PI*2/60;var point=project(x+Math.cos(a)*radius,.17,z+Math.sin(a)*radius);if(i==0)p.moveTo(point.x,point.y);else p.lineTo(point.x,point.y);}g.setColor(color);g.fill(p);g.setStroke(new BasicStroke(1));g.setColor(new Color(0x89d1d5));g.draw(p);}
    private void outlineTile(Graphics2D g,int tile,Color c){double x=BedMap.x(tile),z=BedMap.z(tile);Path2D p=new Path2D.Double();for(int i=0;i<4;i++){double[] v=VERTICES[i];var point=project(x+v[0],.19,z+v[2]);if(i==0)p.moveTo(point.x,point.y);else p.lineTo(point.x,point.y);}p.closePath();g.setColor(c);g.fill(p);g.setStroke(new BasicStroke(1.5f));g.draw(p);}
}
