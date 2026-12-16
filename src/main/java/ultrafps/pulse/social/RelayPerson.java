package ultrafps.pulse.social;
import java.util.UUID;
import ultrafps.pulse.cosmetics.CosmeticsLook;
/** Authenticated relay account and its public appearance, never account credentials. */
public record RelayPerson(UUID uuid,String name,CosmeticsLook look) {}
