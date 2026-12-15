package ultrafps.pulse.security;

import java.util.HashMap;
import java.util.Map;

/** A bounded response assembled only after an explicit local copy request. */
public final class RequestedText {
    private String request = "";
    private long expires;
    private int expected;
    private final Map<Integer,String> chunks = new HashMap<>();

    public void request(String id, long now) {
        clear();
        if (id == null || id.isEmpty() || id.length() > 128) return;
        request = id;
        expires = now + 15_000;
    }

    public String accept(String id, int index, int count, String text, long now) {
        if (request.isEmpty() || !request.equals(id) || now > expires || count < 1 || count > 128
                || index < 0 || index >= count || text == null || text.length() > 8192
                || expected != 0 && expected != count) return null;
        expected = count;
        chunks.put(index, text);
        if (chunks.size() != count) return null;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (!chunks.containsKey(i)) return null;
            result.append(chunks.get(i));
        }
        clear();
        return result.toString();
    }

    public void clear() { request = ""; expires = 0; expected = 0; chunks.clear(); }
}
