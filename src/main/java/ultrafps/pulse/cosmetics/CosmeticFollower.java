package ultrafps.pulse.cosmetics;

/** Stable following motion, with bounded elapsed time and explicit teleport handling. */
public final class CosmeticFollower {
    public double x,y,z,previousX,previousY,previousZ;
    public boolean initialized;
    public void advance(double tx,double ty,double tz,double seconds){
        if(!Double.isFinite(tx)||!Double.isFinite(ty)||!Double.isFinite(tz)||!Double.isFinite(seconds)||seconds<0||Math.abs(tx)>3e7||Math.abs(tz)>3e7||Math.abs(ty)>3e7)return;
        if(!initialized||(tx-x)*(tx-x)+(ty-y)*(ty-y)+(tz-z)*(tz-z)>64){x=previousX=tx;y=previousY=ty;z=previousZ=tz;initialized=true;return;}
        previousX=x;previousY=y;previousZ=z;double amount=1-Math.exp(-Math.min(seconds,.2)*6);x+=(tx-x)*amount;y+=(ty-y)*amount;z+=(tz-z)*amount;
    }
    public double ix(double partial){return previousX+(x-previousX)*Math.clamp(partial,0,1);}
    public double iy(double partial){return previousY+(y-previousY)*Math.clamp(partial,0,1);}
    public double iz(double partial){return previousZ+(z-previousZ)*Math.clamp(partial,0,1);}
}
