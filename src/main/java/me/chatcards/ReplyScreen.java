package me.chatcards;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ReplyScreen extends Screen {
    private Cards.Card target;
    private TextFieldWidget field;

    ReplyScreen() { super(Text.literal("Reply")); }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Cards.draw(ctx, true);
        for (Cards.Card c : Cards.visible(true)) {
            if (c == target) continue;
            int by = c.y + c.h + 2;
            boolean hover = inButton(c, mx, my);
            ctx.fill(c.x, by, c.x + 50, by + 16, hover ? Config.fg() : Config.bg());
            ctx.drawText(textRenderer, "REPLY", c.x + 10, by + 4, hover ? Config.bg() : Config.fg(), false);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, Cards.list.isEmpty() ? "No messages yet" : "Enter sends · Esc closes",
                width / 2, height - 20, 0xFFB0B0B0);
        super.render(ctx, mx, my, delta);
    }

    private boolean inButton(Cards.Card c, double mx, double my) {
        int by = c.y + c.h + 2;
        return mx >= c.x && mx < c.x + 50 && my >= by && my < by + 16;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (Cards.Card c : Cards.visible(true)) {
                if (c != target && inButton(c, click.x(), click.y())) {
                    clearChildren();
                    target = c;
                    field = new TextFieldWidget(textRenderer, c.x, c.y + c.h + 2, Cards.W, 16, Text.literal("Reply"));
                    field.setMaxLength(1000);
                    addDrawableChild(field);
                    setFocused(field);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        boolean enter = input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER;
        if (enter && target != null && !field.getText().isBlank()) {
            Bridge.reply(target, field.getText().trim());
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
