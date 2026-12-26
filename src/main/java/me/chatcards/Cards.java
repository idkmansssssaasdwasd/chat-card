package me.chatcards;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import java.util.*;

public class Cards {
    static final int W = 170;

    static class Card {
        String chatId, messageId, title, text;
        long born = System.currentTimeMillis();
        int x, y, h; // last drawn position, used for clicks
    }

    static final List<Card> list = new ArrayList<>();

    static void add(String chatId, String messageId, String source, String chat, String sender, String text) {
        Card c = new Card();
        c.chatId = chatId;
        c.messageId = messageId;
        c.title = (source.equals("discord") ? "DC " : "WA ") + chat + " · " + sender;
        c.text = text;
        list.add(0, c);
        while (list.size() > 20) list.remove(list.size() - 1);
    }

    static List<Card> visible(boolean replying) {
        long now = System.currentTimeMillis();
        return list.stream()
                .filter(c -> replying || now - c.born < Config.get.seconds * 1000L)
                .limit(Config.get.maxCards).toList();
    }

    static void draw(DrawContext ctx, boolean replying) {
        Config.theme();
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        int x = Config.get.left ? 8 : ctx.getScaledWindowWidth() - W - 8;
        int y = 8;
        for (Card c : visible(replying)) {
            List<OrderedText> lines = tr.wrapLines(StringVisitable.plain(c.text), W - 14);
            int shown = Math.min(lines.size(), 4);
            c.x = x;
            c.y = y;
            c.h = 20 + shown * 10;
            ctx.fill(x, y, x + W, y + c.h, Config.bg());
            ctx.fill(x, y, x + 2, y + c.h, Config.fg());
            ctx.drawText(tr, tr.trimToWidth(c.title, W - 14), x + 8, y + 5, Config.dim(), false);
            for (int i = 0; i < shown; i++)
                ctx.drawText(tr, lines.get(i), x + 8, y + 17 + i * 10, Config.fg(), false);
            y += c.h + (replying ? 22 : 4);
        }
    }
}
