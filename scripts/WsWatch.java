import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

// Chalao: java scripts/WsWatch.java   (10 second tak live balls print karta hai)
public class WsWatch {
    public static void main(String[] args) throws Exception {
        String url = args.length > 0 ? args[0] : "ws://localhost:8080/ws?matchId=demo";
        HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(URI.create(url), new WebSocket.Listener() {
            public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                System.out.println(data);
                ws.request(1);
                return null;
            }
        }).join();
        Thread.sleep(10_000);
        System.exit(0);
    }
}
