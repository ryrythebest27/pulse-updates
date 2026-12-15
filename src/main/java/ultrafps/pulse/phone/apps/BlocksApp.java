package ultrafps.pulse.phone.apps;
import java.awt.*;import fr.zeffut.mcphone.client.ui.*;
public final class BlocksApp extends GameApp {
    private int selected=-1;private double dragX,dragY,startX,startY;private boolean dragging;private long flashMask,flashAt;private String notice="";
    private static final Color[] COLORS={new Color(0xE3A34B),new Color(0x4CB88C),new Color(0x5F94DF),new Color(0xAB7CDA),new Color(0xE7748C),new Color(0x58B7C5)};
    private static final double X=16,Y=161,CELL=31;
    public BlocksApp(){super("pulse_blocks","Block Blast");}
    private BlockPuzzle state(){return PhoneGameStore.get().blocks;}
    @Override public boolean animating(){return dragging||System.currentTimeMillis()-flashAt<450;}
    private void square(Graphics2D g,double x,double y,double size,Color color){Ui.fill(g,color,x+1,y+1,size-2,size-2,Math.max(2,size*.15));Ui.fill(g,Ui.alpha(Color.WHITE,.16),x+3,y+3,size-6,Math.max(2,size*.12),2);}
    @Override public void render(Graphics2D g,Ctx c){AppPaint.bg(g);header(g,c,"Block Blast",null,null);var s=state();AppPaint.text(g,AppPaint.number(s.score),18,125,29,Ui.text());Ui.text(g,"BEST "+AppPaint.number(s.best),262,121,Ui.font(600,10),Ui.text2(),Ui.Align.RIGHT);AppPaint.text(g,s.combo>1?s.combo+"× streak":"Place blocks. Complete a row or column.",18,146,10,s.combo>1?AppPaint.ORANGE:Ui.text2());
        for(int row=0;row<8;row++)for(int col=0;col<8;col++){int index=row*8+col;Color color=s.board[index]==0?Ui.card2():COLORS[s.board[index]-1];square(g,X+col*CELL,Y+row*CELL,CELL,color);final int xx=col,yy=row;c.button(X+col*CELL,Y+row*CELL,CELL,CELL,()->place(xx,yy));if((flashMask&(1L<<index))!=0&&System.currentTimeMillis()-flashAt<400)Ui.fill(g,Ui.alpha(Color.WHITE,.35*(1-(System.currentTimeMillis()-flashAt)/400d)),X+col*CELL,Y+row*CELL,CELL,CELL,3);}
        for(int slot=0;slot<3;slot++){int shape=s.tray[slot];double left=16+slot*86;if(shape<0)continue;boolean fits=s.any(shape);Color color=fits?COLORS[shape%6]:Ui.text2();double mini=14,px=left+(76-BlockPuzzle.width(shape)*mini)/2,py=441+(52-BlockPuzzle.height(shape)*mini)/2;if(slot==selected)Ui.fill(g,Ui.alpha(color,.16),left,432,76,67,12);if(!(dragging&&selected==slot))for(int[] point:BlockPuzzle.SHAPES[shape])square(g,px+point[0]*mini,py+point[1]*mini,mini,color);final int which=slot;c.button(left,427,76,77,()->selected=which);}
        if(dragging&&selected>=0&&s.tray[selected]>=0){int shape=s.tray[selected];int gx=(int)Math.floor((dragX-X)/CELL),gy=(int)Math.floor((dragY-Y)/CELL);boolean fit=s.fits(shape,gx,gy);for(int[] p:BlockPuzzle.SHAPES[shape])square(g,X+(gx+p[0])*CELL,Y+(gy+p[1])*CELL,CELL,Ui.alpha(fit?COLORS[shape%6]:Ui.RED,.55));}
        if(s.over){Ui.fill(g,Ui.alpha(Ui.bg(),.94),30,236,220,111,19);AppPaint.center(g,"No more moves",140,270,23,Ui.text());AppPaint.center(g,"Earned "+EMRewards.puzzleReward()+" EM",140,295,13,AppPaint.GREEN);}
        pill(g,c,s.over?"Collect & play again":"Bank & new game",42,518,196,37,AppPaint.GREEN,Color.WHITE,()->{if(EMRewards.newPuzzle())selected=-1;});AppPaint.center(g,notice.isEmpty()?"100 points = 1 EM · 400 EM daily limit":notice,140,575,9,Ui.text2());
    }
    private void place(int x,int y){if(selected<0)return;var result=PhoneGameStore.transaction(v->v.blocks.place(selected,x,y));if(result==null){notice="That shape doesn't fit there";return;}notice=result.cleared()>0?"+"+result.gained()+" · "+result.cleared()+" lines":"+"+result.gained();flashMask=result.mask();flashAt=System.currentTimeMillis();selected=-1;}
    @Override public boolean dragStart(double x,double y,boolean horizontal){if(y<425||y>506)return false;int slot=(int)((x-16)/86);if(slot<0||slot>2||state().tray[slot]<0)return false;selected=slot;startX=dragX=x;startY=dragY=y-65;dragging=true;return true;}
    @Override public void drag(double dx,double dy){if(dragging){dragX=startX+dx;dragY=startY+dy;}}
    @Override public void dragEnd(double vx,double vy){if(dragging){place((int)Math.floor((dragX-X)/CELL),(int)Math.floor((dragY-Y)/CELL));dragging=false;}}
    @Override public void onClose(){dragging=false;PhoneGameStore.save();}
}
