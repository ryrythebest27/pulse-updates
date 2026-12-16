package ultrafps.pulse.social;
import java.util.UUID;
/** Short-lived current-server chat. The client never saves or logs message content. */
public record RelayChat(String id,UUID uuid,String name,String text,long at) {}
