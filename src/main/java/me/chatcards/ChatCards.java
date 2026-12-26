package me.chatcards;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ChatCards implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        Bridge.start();
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("chatcards", "main"));
        KeyBinding settings = key("key.chatcards.settings", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        KeyBinding reply = key("key.chatcards.reply", GLFW.GLFW_KEY_G, cat);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (settings.wasPressed()) mc.setScreen(new SettingsScreen());
            while (reply.wasPressed()) mc.setScreen(new ReplyScreen());
        });
        HudElementRegistry.addLast(Identifier.of("chatcards", "cards"), (ctx, tick) -> {
            if (!(net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof ReplyScreen))
                Cards.draw(ctx, false);
        });
    }

    private static KeyBinding key(String id, int code, KeyBinding.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(id, InputUtil.Type.KEYSYM, code, cat));
    }
}
