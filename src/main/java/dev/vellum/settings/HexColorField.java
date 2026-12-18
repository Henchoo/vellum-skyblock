package dev.vellum.settings;

import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

final class HexColorField extends EditBox {
    private static final int DIGITS = 8;
    private static final int TEXT_INSET = 4;
    private static final List<Style> CHANNEL_STYLES = List.of(
            Style.EMPTY, Style.EMPTY.withColor(0xFF7777), Style.EMPTY.withColor(0x75ED75),
            Style.EMPTY.withColor(0x80B9FF));

    private final Font font;
    private boolean colorize;

    HexColorField(Font font, int width, Component label, int color, IntConsumer update) {
        super(font, 0, 0, width, 20, label);
        this.font = font;
        setMaxLength(DIGITS);
        setTextColor(0xFFFFFFFF);
        setTextColorUneditable(0xFFB0B0B0);
        setColor(color);
        addFormatter((text, offset) -> {
            if (!colorize) return null;
            return sink -> {
                for (int i = 0; i < text.length(); i++) {
                    if (!sink.accept(i, CHANNEL_STYLES.get((offset + i) / 2), text.charAt(i))) return false;
                }
                return true;
            };
        });
        setResponder(ignored -> {
            String digits = getValue();
            if (digits.length() < DIGITS) {
                int cursor = getCursorPosition();
                setValue(digits.substring(0, cursor) + "F".repeat(DIGITS - digits.length()) + digits.substring(cursor));
                moveCursorTo(cursor, false);
            } else if (digits.matches("[0-9a-fA-F]{8}")) {
                update.accept(Integer.parseUnsignedInt(digits, 16));
            }
        });
    }

    void setColor(int color) {
        String digits = HexFormat.of().withUpperCase().toHexDigits(color);
        if (!digits.equals(getValue())) {
            int cursor = getCursorPosition();
            setValue(digits);
            moveCursorTo(cursor, false);
        }
    }

    @Override
    public void insertText(String input) {
        String digits = input.startsWith("#") ? input.substring(1) : input;
        if ((!input.isEmpty() && digits.isEmpty()) || !digits.matches("[0-9a-fA-F]{0,8}")) return;
        if (getHighlighted().isEmpty() && !digits.isEmpty()) {
            setHighlightPos(getCursorPosition() + digits.length());
        }
        super.insertText(digits.toUpperCase(Locale.ROOT));
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        colorize = isMouseOver(mouseX, mouseY);
        super.extractWidgetRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0 || !active || !isMouseOver(mouseX, mouseY)) return false;
        double textX = mouseX - getX() - TEXT_INSET;
        String digits = getValue();
        if (textX < 0 || textX >= font.width(digits)) return false;
        for (int end = 2; end <= DIGITS; end += 2) {
            if (textX < font.width(digits.substring(0, end))) {
                int shift = (DIGITS - end) * 4;
                int color = Integer.parseUnsignedInt(digits, 16);
                int channel = (color >>> shift) & 0xFF;
                int step = (int) Math.copySign(Math.ceil(Math.abs(vertical)), vertical);
                int updated = Math.clamp((long) channel + step, 0, 255);
                setColor((color & ~(0xFF << shift)) | (updated << shift));
                return true;
            }
        }
        return false;
    }
}
