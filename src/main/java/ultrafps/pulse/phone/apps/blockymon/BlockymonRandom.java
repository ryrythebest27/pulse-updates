package ultrafps.pulse.phone.apps.blockymon;
/** Saved random state makes unfinished encounters exactly resumable. */
public final class BlockymonRandom {
    public long state;
    public BlockymonRandom(){this(1);}
    public BlockymonRandom(long seed){state=seed==0?0x6a09e667f3bcc909L:seed;}
    public long next(){long x=state;x^=x<<13;x^=x>>>7;x^=x<<17;state=x;return x;}
    public int pick(int bound){if(bound<=0)throw new IllegalArgumentException("Random bound");return (int)Long.remainderUnsigned(next(),bound);}
    public boolean chance(int percent){return pick(100)<percent;}
    public String id(){return new java.util.UUID(next(),next()).toString();}
}
