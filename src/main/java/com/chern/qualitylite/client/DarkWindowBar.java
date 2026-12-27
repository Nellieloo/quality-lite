package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QualityLite;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.WinReg;
import com.sun.jna.ptr.IntByReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFWNativeWin32;

/**
 * Dark Window Bar: paints the title bar of the game window dark when Windows is set to the dark app theme
 * (or always, depending on the config). Windows only, silently does nothing anywhere else.
 */
public final class DarkWindowBar {
    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;       // Windows 10 20H1 and later
    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE_OLD = 19;   // early Windows 10 builds
    private static final int SWP_FLAGS = 0x0001 | 0x0002 | 0x0004 | 0x0010 | 0x0020; // nosize|nomove|nozorder|noactivate|framechanged

    private interface Dwm extends Library {
        int DwmSetWindowAttribute(Pointer hwnd, int attribute, IntByReference value, int size);
    }

    private interface User32Lite extends Library {
        boolean SetWindowPos(Pointer hwnd, Pointer after, int x, int y, int cx, int cy, int flags);
    }

    private static Dwm dwm;
    private static User32Lite user32;
    private static boolean failed;
    private static long lastWindow;
    private static int lastState = -1; // -1 = never applied, 0 = light, 1 = dark
    private static int ticks;

    public static void init() {
        if (Util.getPlatform() != Util.OS.WINDOWS) return;
        MinecraftForge.EVENT_BUS.addListener(DarkWindowBar::onTick);
    }

    private static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || failed) return;
        // the first check happens as soon as the game is running, then the theme is polled every few seconds
        if (ticks++ % 100 != 1) return;
        try {
            refresh();
        } catch (Throwable t) {
            failed = true;
            QualityLite.LOGGER.warn("Dark window bar is not available: {}", t.toString());
        }
    }

    private static void refresh() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (window == 0L) return;
        int wanted;
        if (!QLConfig.darkBarEnabled) {
            if (lastState != 1) return; // never touched, nothing to undo
            wanted = 0;
        } else {
            wanted = switch (QLConfig.darkBarMode) {
                case DARK -> 1;
                case LIGHT -> 0;
                case AUTO -> systemUsesDarkTheme() ? 1 : 0;
            };
        }
        if (wanted == lastState && window == lastWindow) return;
        apply(window, wanted == 1);
        lastWindow = window;
        lastState = wanted;
    }

    private static boolean systemUsesDarkTheme() {
        try {
            return Advapi32Util.registryGetIntValue(WinReg.HKEY_CURRENT_USER,
                    "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize", "AppsUseLightTheme") == 0;
        } catch (RuntimeException e) {
            return false; // value missing: old Windows, light theme
        }
    }

    private static void apply(long glfwWindow, boolean dark) {
        long handle = GLFWNativeWin32.glfwGetWin32Window(glfwWindow);
        if (handle == 0L) return;
        if (dwm == null) {
            dwm = Native.load("dwmapi", Dwm.class);
            user32 = Native.load("user32", User32Lite.class);
        }
        Pointer hwnd = new Pointer(handle);
        IntByReference value = new IntByReference(dark ? 1 : 0);
        if (dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, value, 4) != 0) {
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_OLD, value, 4);
        }
        // makes Windows redraw the frame right away
        user32.SetWindowPos(hwnd, null, 0, 0, 0, 0, SWP_FLAGS);
    }

    private DarkWindowBar() {}
}
