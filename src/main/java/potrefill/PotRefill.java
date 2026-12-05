package potrefill;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class PotRefill implements ClientModInitializer {
    private Config config;
    private int cooldown;
    private final Map<String, Integer> lastCounts = new HashMap<>();

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("potrefill", "main"));
        KeyBinding toggle = key("toggle", GLFW.GLFW_KEY_R, category);
        KeyBinding gui = key("gui", GLFW.GLFW_KEY_O, category);
        KeyBinding next = key("preset", GLFW.GLFW_KEY_P, category);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                config.enabled = !config.enabled;
                config.save();
                message(client, "Pot Refill: " + (config.enabled ? "ON" : "OFF"));
            }
            while (next.wasPressed()) {
                config.active = (config.active + 1) % 3;
                config.save();
                lastCounts.clear();
                message(client, "Pot Refill: preset " + (config.active + 1));
            }
            while (gui.wasPressed()) {
                client.setScreen(new RefillScreen(config.copy(), edited -> {
                    config = edited;
                    config.save();
                    lastCounts.clear();
                }));
            }
            if (client.player == null) {
                lastCounts.clear();
                return;
            }
            warnLow(client);
            refill(client);
        });

        HudElementRegistry.addLast(Identifier.of("potrefill", "counter"), (context, tickCounter) -> drawHud(context));
    }

    private static KeyBinding key(String name, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.potrefill." + name, InputUtil.Type.KEYSYM, code, category));
    }

    private static void message(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal(text), true);
    }

    private Set<String> assigned() {
        Set<String> result = new LinkedHashSet<>();
        Config.Preset preset = config.preset();
        for (int i = 0; i < 9; i++) if (preset.on[i] && !preset.types[i].isEmpty()) result.add(preset.types[i]);
        return result;
    }

    private void warnLow(MinecraftClient client) {
        // Counts are unreliable while items are being moved around in a screen
        if (client.currentScreen != null) return;
        for (String type : assigned()) {
            int now = Potions.count(client.player.getInventory(), type);
            Integer before = lastCounts.put(type, now);
            if (config.enabled && config.lowWarning && before != null && now < before && now <= config.lowThreshold) {
                message(client, "Low stock: " + Potions.icon(type).getName().getString() + " (" + now + " left)");
            }
        }
    }

    private void refill(MinecraftClient client) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        ClientPlayerEntity player = client.player;
        if (!config.enabled || client.interactionManager == null) return;
        if (client.currentScreen != null || player.currentScreenHandler != player.playerScreenHandler) return;
        if (!player.isAlive() || player.isSpectator() || !player.currentScreenHandler.getCursorStack().isEmpty()) return;

        Config.Preset preset = config.preset();
        for (int hotbar = 0; hotbar < 9; hotbar++) {
            // Any item already in the slot blocks it, so nothing is ever replaced
            if (!preset.on[hotbar] || preset.types[hotbar].isEmpty()) continue;
            if (!player.getInventory().getStack(hotbar).isEmpty()) continue;
            int slot = Potions.find(player.getInventory(), preset.types[hotbar], config.priority);
            if (slot < 0) continue;
            client.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, hotbar,
                    SlotActionType.SWAP, player);
            cooldown = Math.max(1, config.delayTicks);
            return;
        }
    }

    private void drawHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!config.hud || !config.enabled || client.player == null || client.options.hudHidden) return;
        int y = 4;
        for (String type : assigned()) {
            ItemStack icon = Potions.icon(type);
            if (icon.isEmpty()) continue;
            context.drawItem(icon, 4, y);
            context.drawTextWithShadow(client.textRenderer,
                    "x" + Potions.count(client.player.getInventory(), type), 24, y + 4, 0xFFFFFFFF);
            y += 18;
        }
    }
}
