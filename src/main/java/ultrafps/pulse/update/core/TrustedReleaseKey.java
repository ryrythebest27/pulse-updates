package ultrafps.pulse.update.core;

import java.security.*;

/** Public verification key only. Its private counterpart never enters the client or repository. */
public final class TrustedReleaseKey {
    public static final String X509="MCowBQYDK2VwAyEAhzNqkkxglnFWIiOv6ZhLi2m7DoSHwaLdCFirXKUwico=";
    private TrustedReleaseKey(){}
    public static PublicKey get()throws GeneralSecurityException {return SignedRelease.publicKey(X509);}
}
