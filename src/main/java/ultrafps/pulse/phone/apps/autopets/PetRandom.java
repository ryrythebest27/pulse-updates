package ultrafps.pulse.phone.apps.autopets;

/** SplitMix64: one saved word makes rerolls and resumed battles reproducible. */
public final class PetRandom {
    public long state;
    public PetRandom(long state){this.state=state;}
    public long next(){long z=(state+=0x9e3779b97f4a7c15L);z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;z=(z^(z>>>27))*0x94d049bb133111ebL;return z^(z>>>31);}
    public int bound(int n){if(n<1)throw new IllegalArgumentException("Invalid random bound");return (int)Long.remainderUnsigned(next(),n);}
}
