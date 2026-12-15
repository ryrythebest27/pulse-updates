package ultrafps.pulse.phone;
/** Shared headroom below the relay's rate limit, including chess, apps and badges. */
public final class PhoneRelayBudget {
    private static long last;
    private PhoneRelayBudget(){}
    public static synchronized boolean take(long now){if(now<last)last=0;if(now-last<320)return false;last=now;return true;}
}
