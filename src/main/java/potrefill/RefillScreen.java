package potrefill;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Consumer;

public class RefillScreen extends Screen {
    private final Config draft;
    private final Consumer<Config> onSave;
    private final List<String> families = Potions.families();
    private int selected;

    public RefillScreen(Config draft, Consumer<Config> onSave) {
        super(Text.literal("Pot Refill"));
        this.draft = draft;
        this.onSave = onSave;
    }

    @Override
    protected void init() {
        int left = width / 2 - 126;
        for (int i = 0; i < 9; i++) {
            int index = i;
            button(left + i * 28, 36, 26, "", () -> selected = index);
        }
        Config.Preset preset = draft.preset();
        button(left, 90, 60, "< Prev", () -> cycle(-1));
        button(left + 64, 90, 60, "Next >", () -> cycle(1));
        button(left + 128, 90, 60, "None", () -> draft.preset().types[selected] = "");
        button(left + 192, 90, 60, "Slot: " + (preset.on[selected] ? "On" : "Off"),
                () -> draft.preset().on[selected] = !draft.preset().on[selected]);

        button(left, 114, 124, "Refill: " + onOff(draft.enabled), () -> draft.enabled = !draft.enabled);
        button(left + 128, 114, 124, "Preset: " + (draft.active + 1), () -> draft.active = (draft.active + 1) % 3);
        button(left, 138, 124, "HUD: " + onOff(draft.hud), () -> draft.hud = !draft.hud);
        button(left + 128, 138, 124, "Low warning: " + onOff(draft.lowWarning), () -> draft.lowWarning = !draft.lowWarning);
        button(left, 162, 124, "Prefer: " + draft.priority,
                () -> draft.priority = Config.Priority.values()[(draft.priority.ordinal() + 1) % 3]);
        addDrawableChild(new DelaySlider(left + 128, 162));

        button(left, 186, 124, "Key Binds", () -> client.setScreen(new KeybindsScreen(this, client.options)));
        button(left + 128, 186, 124, "Clear All", () -> java.util.Arrays.fill(draft.preset().types, ""));
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            onSave.accept(draft.copy());
            close();
        }).dimensions(left, 210, 124, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> close())
                .dimensions(left + 128, 210, 124, 20).build());
    }

    private void button(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            action.run();
            clearAndInit();
        }).dimensions(x, y, w, 20).build());
    }

    private static String onOff(boolean value) {
        return value ? "On" : "Off";
    }

    private void cycle(int step) {
        int current = Math.max(0, families.indexOf(draft.preset().types[selected]));
        draft.preset().types[selected] = families.get(Math.floorMod(current + step, families.size()));
    }

    private String status(int slot) {
        Config.Preset preset = draft.preset();
        String type = preset.types[slot];
        if (type.isEmpty()) return "No potion assigned";
        if (!preset.on[slot]) return "Off";
        if (client.player == null) return "";
        ItemStack held = client.player.getInventory().getStack(slot);
        if (Potions.matches(held, type)) return "Ready";
        if (!held.isEmpty()) return "Blocked by another item";
        return Potions.count(client.player.getInventory(), type) > 0 ? "Waiting" : "Out of stock";
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFFFF);
        int left = width / 2 - 126;
        for (int i = 0; i < 9; i++) {
            ItemStack icon = Potions.icon(draft.preset().types[i]);
            if (icon.isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, String.valueOf(i + 1), left + i * 28 + 13, 42, 0xFFAAAAAA);
            } else {
                context.drawItem(icon, left + i * 28 + 5, 38);
            }
        }
        ItemStack icon = Potions.icon(draft.preset().types[selected]);
        String name = icon.isEmpty() ? "None" : icon.getName().getString();
        context.drawCenteredTextWithShadow(textRenderer, "Slot " + (selected + 1) + ": " + name, width / 2, 62, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, status(selected), width / 2, 75, 0xFFAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private class DelaySlider extends SliderWidget {
        DelaySlider(int x, int y) {
            super(x, y, 124, 20, Text.empty(), (Math.max(1, Math.min(20, draft.delayTicks)) - 1) / 19.0);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal("Delay: " + draft.delayTicks + " ticks"));
        }

        @Override
        protected void applyValue() {
            draft.delayTicks = 1 + (int) Math.round(value * 19);
        }
    }
}
