package com.killstreak.hud;

import com.killstreak.config.KillstreakConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

public class KillstreakHud {
    private static final Identifier HUD_ID = Identifier.of("killstreak", "overlay");

    private static String activeTitle = "";
    private static String activeSubtitle = "";
    private static long triggerTimeMs = 0L;

    public static void register() {
        HudElementRegistry.addLast(HUD_ID, KillstreakHud::render);
    }

    public static void show(String title, String subtitle) {
        activeTitle = title == null ? "" : title;
        activeSubtitle = subtitle == null ? "" : subtitle;
        triggerTimeMs = System.currentTimeMillis();
    }

    public static void clear() {
        triggerTimeMs = 0L;
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        KillstreakConfig cfg = KillstreakConfig.get();
        if (!cfg.enabled || triggerTimeMs == 0L) {
            return;
        }
        renderOverlay(context, cfg, System.currentTimeMillis() - triggerTimeMs, activeTitle, activeSubtitle);
    }

    public static void renderOverlay(DrawContext context, KillstreakConfig cfg, long elapsed, String titleStr, String subtitleStr) {
        long totalDuration = (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs;
        if (totalDuration <= 0 || elapsed < 0 || elapsed >= totalDuration) {
            return;
        }

        float alphaFloat;
        if (cfg.fadeInMs > 0 && elapsed < cfg.fadeInMs) {
            alphaFloat = elapsed / (float) cfg.fadeInMs;
        } else if (elapsed < cfg.fadeInMs + cfg.stayMs) {
            alphaFloat = 1.0f;
        } else if (cfg.fadeOutMs > 0) {
            long fadeElapsed = elapsed - cfg.fadeInMs - cfg.stayMs;
            alphaFloat = 1.0f - (fadeElapsed / (float) cfg.fadeOutMs);
        } else {
            alphaFloat = 0.0f;
        }

        int alpha = Math.max(0, Math.min(255, (int) (alphaFloat * 255.0f)));
        if (alpha < 5) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }
        TextRenderer tr = client.textRenderer;
        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();
        float centerX = screenW / 2.0f;
        float centerY = screenH / 2.0f + cfg.yOffset;

        int titleRgb = KillstreakConfig.parseHexColor(cfg.titleColor, 0xFF3B30);
        int subtitleRgb = KillstreakConfig.parseHexColor(cfg.subtitleColor, 0xFFFFFF);
        int titleArgb = (alpha << 24) | titleRgb;
        int subtitleArgb = (alpha << 24) | subtitleRgb;

        Matrix3x2fStack matrices = context.getMatrices();

        float titleHeight = tr.fontHeight * cfg.titleScale;

        float popScale = 1.0f;
        if (cfg.fadeInMs > 0 && elapsed < cfg.fadeInMs) {
            float progress = elapsed / (float) cfg.fadeInMs;
            popScale = 1.25f - 0.25f * progress;
        }

        if (!titleStr.isEmpty()) {
            MutableText titleText = Text.literal(titleStr).setStyle(Style.EMPTY.withBold(cfg.titleBold));
            int titleW = tr.getWidth(titleText);

            matrices.pushMatrix();
            matrices.translate(centerX, centerY);
            matrices.scale(cfg.titleScale * popScale, cfg.titleScale * popScale);
            context.drawText(tr, titleText, -titleW / 2, -tr.fontHeight / 2, titleArgb, cfg.shadow);
            matrices.popMatrix();
        }

        if (!subtitleStr.isEmpty()) {
            Text subText = Text.literal(subtitleStr);
            int subW = tr.getWidth(subText);
            float subY = centerY + (titleHeight / 2.0f) + 6.0f;

            matrices.pushMatrix();
            matrices.translate(centerX, subY);
            matrices.scale(cfg.subtitleScale, cfg.subtitleScale);
            context.drawText(tr, subText, -subW / 2, 0, subtitleArgb, cfg.shadow);
            matrices.popMatrix();
        }
    }
}
