package me.chatcards;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.*;

/** "Index card" menu: numbered sections on the left, plain rows on the right. */
public class SettingsScreen extends Screen {
    private static final String[] TABS = {"01  discord", "02  whatsapp", "03  look"};
    private static final int PW = 320, PH = 200, ROW = 18;
    private int tab, scroll;

    SettingsScreen() { super(Text.literal("Chat Cards")); }

    @Override
    public boolean shouldPause() { return false; }

    private record Row(String label, String value, Runnable action) { }

    private List<Row> rows() {
        Config c = Config.get;
        List<Row> out = new ArrayList<>();
        if (tab < 2) {
            String source = tab == 0 ? "discord" : "whatsapp";
            for (Bridge.Chat chat : Bridge.chats) {
                if (!chat.source().equals(source)) continue;
                out.add(new Row(chat.name(), c.enabled.contains(chat.id()) ? "■" : "□", () -> {
                    if (!c.enabled.remove(chat.id())) c.enabled.add(chat.id());
                }));
            }
        } else {
            out.add(new Row("side", c.left ? "left" : "right", () -> c.left = !c.left));
            out.add(new Row("paper", c.light ? "white" : "black", () -> c.light = !c.light));
            out.add(new Row("stays for", c.seconds + "s", () -> c.seconds = c.seconds >= 30 ? 5 : c.seconds + 5));
            out.add(new Row("cards at once", "" + c.maxCards, () -> c.maxCards = c.maxCards % 4 + 1));
        }
        return out;
    }

    private int px() { return (width - PW) / 2; }
    private int py() { return (height - PH) / 2; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Config.theme();
        int x = px(), y = py();
        ctx.fill(x, y, x + PW, y + PH, Config.bg());
        ctx.drawText(textRenderer, "chat cards", x + 12, y + 12, Config.fg(), false);
        ctx.fill(x + 12, y + 26, x + PW - 12, y + 27, Config.fg());
        for (int i = 0; i < TABS.length; i++)
            ctx.drawText(textRenderer, TABS[i], x + 12, y + 38 + i * ROW, i == tab ? Config.fg() : Config.dim(), false);
        List<Row> rows = rows();
        for (int i = scroll; i < rows.size() && i < scroll + 8; i++) {
            Row r = rows.get(i);
            int ry = y + 34 + (i - scroll) * ROW;
            boolean hover = mx >= x + 100 && mx < x + PW - 12 && my >= ry && my < ry + ROW;
            if (hover) ctx.fill(x + 100, ry, x + PW - 12, ry + ROW, Config.fg());
            int color = hover ? Config.bg() : Config.fg();
            ctx.drawText(textRenderer, textRenderer.trimToWidth(r.label, 160), x + 106, ry + 5, color, false);
            ctx.drawText(textRenderer, r.value, x + PW - 18 - textRenderer.getWidth(r.value), ry + 5, color, false);
        }
        if (rows.isEmpty()) ctx.drawText(textRenderer, "nothing here yet", x + 106, y + 39, Config.dim(), false);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(Bridge.status, PW - 24), x + 12, y + PH - 14, Config.dim(), false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = px(), y = py();
        for (int i = 0; i < TABS.length; i++) {
            if (mx >= x && mx < x + 96 && my >= y + 34 + i * ROW && my < y + 34 + (i + 1) * ROW) {
                tab = i;
                scroll = 0;
                return true;
            }
        }
        List<Row> rows = rows();
        if (mx >= x + 100 && mx < x + PW - 12 && my >= y + 34 && my < y + 34 + 8 * ROW) {
            int i = scroll + (int) ((my - y - 34) / ROW);
            if (i < rows.size()) {
                rows.get(i).action.run();
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll = Math.max(0, Math.min(rows().size() - 8, scroll - (int) Math.signum(v)));
        return true;
    }
}
