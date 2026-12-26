package me.chatcards;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;

public class Bridge {
    record Chat(String id, String source, String name) { }

    static final List<Chat> chats = new ArrayList<>();
    static String status = "bridge offline";
    private static volatile WebSocket socket;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    static void start() {
        ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "chatcards-bridge");
            t.setDaemon(true);
            return t;
        });
        ex.scheduleWithFixedDelay(() -> {
            if (socket != null && !socket.isOutputClosed() && !socket.isInputClosed()) return;
            try {
                socket = HTTP.newWebSocketBuilder()
                        .buildAsync(URI.create("ws://127.0.0.1:8765"), new Listener())
                        .get(3, TimeUnit.SECONDS);
            } catch (Exception e) { socket = null; }
        }, 0, 5, TimeUnit.SECONDS);
    }

    static void reply(Cards.Card card, String text) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "reply");
        o.addProperty("chatId", card.chatId);
        o.addProperty("messageId", card.messageId);
        o.addProperty("text", text);
        WebSocket s = socket;
        if (s == null) { status = "not sent: bridge offline"; return; }
        s.sendText(o.toString(), true).exceptionally(e -> { status = "send failed"; return null; });
    }

    private static class Listener implements WebSocket.Listener {
        private final StringBuilder buffer = new StringBuilder();

        @Override
        public void onOpen(WebSocket ws) {
            status = "bridge connected";
            ws.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                String json = buffer.toString();
                buffer.setLength(0);
                MinecraftClient.getInstance().execute(() -> handle(json));
            }
            ws.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
            status = "bridge offline";
            socket = null;
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            status = "bridge offline";
            socket = null;
        }
    }

    private static void handle(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        switch (o.get("type").getAsString()) {
            case "chats" -> {
                chats.clear();
                for (JsonElement e : o.getAsJsonArray("chats")) {
                    JsonObject c = e.getAsJsonObject();
                    chats.add(new Chat(s(c, "id"), s(c, "source"), s(c, "name")));
                }
            }
            case "msg" -> {
                if (Config.get.enabled.contains(s(o, "chatId")))
                    Cards.add(s(o, "chatId"), s(o, "messageId"), s(o, "source"), s(o, "chat"), s(o, "sender"), s(o, "text"));
            }
            case "status" -> status = s(o, "text");
        }
    }

    private static String s(JsonObject o, String k) { return o.get(k).getAsString(); }
}
