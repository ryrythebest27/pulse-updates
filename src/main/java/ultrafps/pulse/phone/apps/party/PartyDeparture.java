package ultrafps.pulse.phone.apps.party;

/** A best-effort departure is retried durably for a minute, independently of card commands. */
public final class PartyDeparture {
    public String host,party,token;
    public long expires;
    public void validate(){if(!PartyHost.number(host)||!PartyHost.uuid(party)||!PartyHost.uuid(token)||expires<0||expires>4_102_444_800_000L)throw new IllegalArgumentException("Invalid pending party departure");}
}
