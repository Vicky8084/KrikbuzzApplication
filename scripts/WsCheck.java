import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

// Chalao:  java scripts/WsCheck.java ws://localhost:8080 [since]
public class WsCheck {
    static final Pattern SEQ = Pattern.compile("\"seq\":(\\d+)");

    public static void main(String[] args) throws Exception {
        String base = args.length > 0 ? args[0] : "ws://localhost:8080";
        String since = args.length > 1 ? args[1] : null;
        String url = base + "/ws?matchId=demo" + (since == null ? "" : "&since=" + since);
        int fans = 50;

        List<List<Long>> got = new ArrayList<>();
        Map<Long, List<Long>> arrival = new ConcurrentHashMap<>();
        HttpClient http = HttpClient.newHttpClient();

        for (int i = 0; i < fans; i++) {
            List<Long> seqs = new CopyOnWriteArrayList<>();
            got.add(seqs);
            http.newWebSocketBuilder().buildAsync(URI.create(url), new WebSocket.Listener() {
                final StringBuilder text = new StringBuilder();
                public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                    text.append(data);
                    if (last) {
                        Matcher m = SEQ.matcher(text);
                        if (m.find()) {
                            long seq = Long.parseLong(m.group(1));
                            seqs.add(seq);
                            arrival.computeIfAbsent(seq, k -> new CopyOnWriteArrayList<>()).add(System.nanoTime());
                        }
                        text.setLength(0);
                    }
                    ws.request(1);
                    return null;
                }
            }).join();
        }
        System.out.println(fans + " fans connected, 15 second wait...");
        Thread.sleep(15_000);

        int broken = 0;
        for (List<Long> seqs : got) {
            boolean ok = !seqs.isEmpty() && (since == null || seqs.get(0) == Long.parseLong(since) + 1);
            for (int i = 1; i < seqs.size(); i++) ok &= seqs.get(i) == seqs.get(i - 1) + 1;
            if (!ok) broken++;
        }
        long spread = arrival.values().stream().filter(t -> t.size() == fans)
                .mapToLong(t -> Collections.max(t) - Collections.min(t)).max().orElse(-1);

        System.out.println("Messages (fan 1): " + got.get(0).size());
        System.out.println("Gap/duplicate/khali wale fans: " + broken);
        if (since == null) System.out.println("Pehle aur aakhri fan ke beech max fark: " + spread / 1_000_000 + " ms");
        System.exit(0);
    }
}
