package ultrafps.pulse.social;
import java.net.URI;
/** Deployment is pinned in source, never read from chat, config, imported saves or the server. */
public final class RelayEndpoint {
    public static final boolean DEPLOYED=true;
    private static final String FIXED="wss://pulse-relay.ryrythebest27.workers.dev/v1/ws";
    private RelayEndpoint(){}
    static URI uri(){return URI.create(FIXED);}
}
