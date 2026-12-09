package dev.celestia.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.SharedConstants;
import net.minecraft.client.InputType;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.*;

/** Runs real screen and widget handlers with the window, audio and clipboard replaced. */
public abstract class HeadlessScreenTest {
    protected Minecraft client;
    private MockedStatic<Minecraft> singleton;

    @BeforeEach
    void createClient() throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        client = mock(Minecraft.class, RETURNS_DEEP_STUBS);
        singleton = mockStatic(Minecraft.class);
        singleton.when(Minecraft::getInstance).thenReturn(client);
        Font font = mock(Font.class);
        when(font.plainSubstrByWidth(anyString(), anyInt())).thenAnswer(call -> call.getArgument(0));
        when(font.plainSubstrByWidth(anyString(), anyInt(), anyBoolean())).thenAnswer(call -> call.getArgument(0));
        field(Minecraft.class, client, "font", font);
        field(Minecraft.class, client, "fontFilterFishy", font);
        field(Minecraft.class, client, "options", mock(Options.class, RETURNS_DEEP_STUBS));
        field(Minecraft.class, client, "keyboardHandler", mock(KeyboardHandler.class));
        field(Minecraft.class, client, "gui", mock(Gui.class));
        field(Gui.class, client.gui, "hud", mock(Hud.class));
        when(client.getLastInputType()).thenReturn(InputType.MOUSE);
    }

    protected static void field(Class<?> type, Object owner, String name, Object value) throws ReflectiveOperationException {
        var field = type.getField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }

    protected static void click(Screen screen, AbstractWidget widget) {
        screen.mouseClicked(mouse(widget.getX() + 1, widget.getY() + 1, InputConstants.MOUSE_BUTTON_LEFT), false);
    }

    protected static MouseButtonEvent mouse(double x, double y, int button) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
    }

    protected static KeyEvent key(int scanCode) {
        return new KeyEvent(scanCode, 0, 0);
    }

    @AfterEach
    void releaseClient() {
        if (singleton != null) singleton.close();
    }
}
