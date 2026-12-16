package ultrafps.pulse.phone.apps.party;

import java.util.UUID;

public final class PartyInvite {
    public String token=UUID.randomUUID().toString(),party,host,to,hostName;
    public long expires;
    public void validate(){if(!PartyHost.uuid(token)||!PartyHost.uuid(party)||!PartyHost.number(host)||!PartyHost.number(to)||host.equals(to)||!PartyHost.name(hostName)||expires<0||expires>4102444800000L)throw new IllegalArgumentException("Invalid party invitation");}
}
