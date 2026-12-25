package com.krikbuzz.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

// Chalte hue server par API contract check karta hai:
// BASE_URL=https://... ./mvnw test -Dtest=ContractTest
@EnabledIfEnvironmentVariable(named = "BASE_URL", matches = "http.*")
class ContractTest {

    private static final String BASE = System.getenv().getOrDefault("BASE_URL", "");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(120)).build();

    @Test
    void health() {
        var response = call("GET", "/api/health", null, null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"ok\""));
    }

    @Test
    void signupAndLogin() {
        String email = newEmail();
        String body = "{\"email\":\"" + email + "\",\"password\":\"test12345\",\"name\":\"Contract\"}";
        var signup = call("POST", "/api/auth/signup", null, body);
        assertEquals(200, signup.statusCode());
        assertTrue(signup.body().contains("\"token\"") && signup.body().contains("\"user\""));
        assertEquals(409, call("POST", "/api/auth/signup", null, body).statusCode());

        String login = "{\"email\":\"" + email + "\",\"password\":\"test12345\"}";
        assertEquals(200, call("POST", "/api/auth/login", null, login).statusCode());
        assertEquals(401, call("POST", "/api/auth/login", null, login.replace("test12345", "wrong-pass")).statusCode());
    }

    @Test
    void matchesNeedTokenAndBallsComeInOrder() {
        assertEquals(401, call("GET", "/api/matches", null, null).statusCode());
        String token = token();
        assertTrue(call("GET", "/api/matches", token, null).body().contains("\"demo\""));

        long since = lastSeq(token) - 10;
        var balls = call("GET", "/api/matches/demo/balls?since=" + since, token, null);
        assertEquals(200, balls.statusCode());
        assertTrue(balls.body().startsWith("{\"balls\":["));
        assertContiguous(since, numbers(balls.body(), "seq"));
    }

    @Test
    void webSocketReplaysMissedBallsThenGoesLive() throws Exception {
        long since = lastSeq(token()) - 10;
        var messages = new LinkedBlockingQueue<String>();
        URI uri = URI.create(BASE.replaceFirst("^http", "ws") + "/ws?matchId=demo&since=" + since);
        WebSocket socket = HTTP.newWebSocketBuilder().buildAsync(uri, new WebSocket.Listener() {
            private final StringBuilder text = new StringBuilder();

            @Override
            public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                text.append(data);
                if (last) {
                    messages.add(text.toString());
                    text.setLength(0);
                }
                ws.request(1);
                return null;
            }
        }).join();

        List<Long> seqs = new ArrayList<>();
        while (seqs.size() < 13) {      // 10 purani aur kam se kam 3 live
            String message = messages.poll(30, TimeUnit.SECONDS);
            assertNotNull(message, "no ball for 30 seconds");
            if (message.contains("\"type\":\"ball\"")) seqs.addAll(numbers(message, "seq"));
        }
        socket.abort();
        assertContiguous(since, seqs);
    }

    @Test
    void onePredictionPerOverAndLeaderboard() {
        String token = token();
        String path = "/api/matches/demo/predictions";
        int first = 0;
        String body = "";
        for (int attempt = 0; attempt < 3 && first != 200; attempt++) {   // over beech me badal sakta hai
            String open = call("GET", path + "/open", token, null).body();
            body = "{\"innings\":" + numbers(open, "innings").getFirst()
                    + ",\"over\":" + numbers(open, "over").getFirst() + ",\"bucket\":\"6-10\"}";
            first = call("POST", path, token, body).statusCode();
        }
        assertEquals(200, first);
        assertEquals(409, call("POST", path, token, body).statusCode());
        assertEquals(400, call("POST", path, token, body.replace("6-10", "7-9")).statusCode());
        assertTrue(call("GET", "/api/matches/demo/leaderboard", token, null).body().contains("\"leaderboard\""));
    }

    @Test
    void chatBlocksAbuseAndLimitsRate() {
        String path = "/api/matches/demo/chat";
        assertEquals(422, call("POST", path, token(), "{\"text\":\"you idiot\"}").statusCode());

        String token = token();
        List<CompletableFuture<Integer>> sent = new ArrayList<>();
        for (int i = 0; i < 7; i++) {      // ek saath 7: limit 5 hai
            sent.add(HTTP.sendAsync(request("POST", path, token, "{\"text\":\"good shot\"}"),
                    HttpResponse.BodyHandlers.ofString()).thenApply(HttpResponse::statusCode));
        }
        List<Integer> statuses = sent.stream().map(CompletableFuture::join).toList();
        assertEquals(5, statuses.stream().filter(s -> s == 200).count(), statuses.toString());
        assertEquals(2, statuses.stream().filter(s -> s == 429).count(), statuses.toString());
    }

    @Test
    void askAnswersAndSimulateIsAdminOnly() {
        String token = token();
        var ask = call("POST", "/api/matches/demo/ask", token, "{\"question\":\"What is the score?\"}");
        assertEquals(200, ask.statusCode());
        assertTrue(ask.body().contains("\"answer\""));
        assertEquals(401, call("POST", "/api/matches/demo/simulate", null, "").statusCode());
        assertEquals(403, call("POST", "/api/matches/demo/simulate", token, "").statusCode());
    }

    // ---------- helpers ----------
    private static HttpRequest request(String method, String path, String token, String body) {
        var builder = HttpRequest.newBuilder(URI.create(BASE + path))
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        return builder.build();
    }

    private static HttpResponse<String> call(String method, String path, String token, String body) {
        try {
            return HTTP.send(request(method, path, token, body), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new AssertionError(method + " " + path + " failed: " + e);
        }
    }

    private static String newEmail() {
        return "contract" + System.nanoTime() + "@test.com";
    }

    private static String token() {
        String body = "{\"email\":\"" + newEmail() + "\",\"password\":\"test12345\",\"name\":\"Contract\"}";
        Matcher m = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(call("POST", "/api/auth/signup", null, body).body());
        assertTrue(m.find(), "no token");
        return m.group(1);
    }

    private static long lastSeq(String token) {
        return numbers(call("GET", "/api/matches/demo", token, null).body(), "lastSeq").getFirst();
    }

    private static List<Long> numbers(String json, String field) {
        List<Long> values = new ArrayList<>();
        Matcher m = Pattern.compile("\"" + field + "\":(\\d+)").matcher(json);
        while (m.find()) values.add(Long.parseLong(m.group(1)));
        return values;
    }

    private static void assertContiguous(long since, List<Long> seqs) {
        assertFalse(seqs.isEmpty());
        for (int i = 0; i < seqs.size(); i++) {
            assertEquals(since + 1 + i, seqs.get(i).longValue(), "gap or duplicate in " + seqs);
        }
    }
}
