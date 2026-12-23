package com.killstreak.config;

import com.killstreak.audio.KillstreakSound;
import com.killstreak.hud.KillstreakHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Path;

public class KillstreakConfigScreen extends Screen {
    private final Screen parent;
    private final KillstreakConfig cfg = KillstreakConfig.get();

    private TextFieldWidget titleFormatField;
    private TextFieldWidget subtitleFormatField;
    private TextFieldWidget titleColorField;
    private TextFieldWidget subtitleColorField;
    private TextFieldWidget titleScaleField;
    private TextFieldWidget subtitleScaleField;
    private TextFieldWidget yOffsetField;
    private TextFieldWidget stayMsField;
    private TextFieldWidget soundSourceField;
    private TextFieldWidget soundVolumeField;
    private TextFieldWidget timeoutField;

    private long previewStartMs = 0L;

    public KillstreakConfigScreen(Screen parent) {
        super(Text.translatable("killstreak.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int colW = 150;
        int gap = 12;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;
        int y = 34;
        int rowH = 26;

        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.enabled", cfg.enabled), btn -> {
            cfg.enabled = !cfg.enabled;
            btn.setMessage(toggleText("killstreak.enabled", cfg.enabled));
        }).dimensions(leftX, y, colW, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.translatable("killstreak.target_mode").append(": ").append(Text.translatable(cfg.targetMode.getTranslationKey())),
                btn -> {
                    cfg.targetMode = cfg.targetMode.next();
                    btn.setMessage(Text.translatable("killstreak.target_mode").append(": ").append(Text.translatable(cfg.targetMode.getTranslationKey())));
                }).dimensions(rightX, y, colW, 20).build());
        y += rowH;

        titleFormatField = addField(leftX, y + 10, colW, cfg.titleFormat, 64);
        subtitleFormatField = addField(rightX, y + 10, colW, cfg.subtitleFormat, 64);
        y += rowH + 10;

        titleColorField = addField(leftX, y + 10, colW - 24, cfg.titleColor, 16);
        subtitleColorField = addField(rightX, y + 10, colW - 24, cfg.subtitleColor, 16);
        y += rowH + 10;

        titleScaleField = addField(leftX, y + 10, colW, String.valueOf(cfg.titleScale), 8);
        subtitleScaleField = addField(rightX, y + 10, colW, String.valueOf(cfg.subtitleScale), 8);
        y += rowH + 10;

        yOffsetField = addField(leftX, y + 10, colW, String.valueOf(cfg.yOffset), 8);
        stayMsField = addField(rightX, y + 10, colW, String.valueOf(cfg.stayMs), 8);
        y += rowH + 10;

        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.shadow", cfg.shadow), btn -> {
            cfg.shadow = !cfg.shadow;
            btn.setMessage(toggleText("killstreak.shadow", cfg.shadow));
        }).dimensions(leftX, y, colW, 20).build());

        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.reset_on_death", cfg.resetOnDeath), btn -> {
            cfg.resetOnDeath = !cfg.resetOnDeath;
            btn.setMessage(toggleText("killstreak.reset_on_death", cfg.resetOnDeath));
        }).dimensions(rightX, y, colW, 20).build());
        y += rowH;

        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.sound_enabled", cfg.soundEnabled), btn -> {
            cfg.soundEnabled = !cfg.soundEnabled;
            btn.setMessage(toggleText("killstreak.sound_enabled", cfg.soundEnabled));
        }).dimensions(leftX, y, colW, 20).build());

        soundVolumeField = addField(rightX, y + 10, colW, String.valueOf((int) (cfg.soundVolume * 100)), 6);
        y += rowH + 10;

        soundSourceField = addField(leftX, y + 10, colW * 2 + gap, cfg.soundSource, 256);
        y += rowH + 10;

        timeoutField = addField(leftX, y + 10, colW, String.valueOf(cfg.resetTimeoutSeconds), 6);
        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.open_sounds"), btn -> {
            Path soundsDir = KillstreakConfig.getSoundsDir();
            Util.getOperatingSystem().open(soundsDir.toFile());
        }).dimensions(rightX, y + 10, colW, 20).build());

        int bottomY = this.height - 28;
        int btnW = 100;
        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.preview"), btn -> {
            applyFieldsToConfig();
            previewStartMs = System.currentTimeMillis();
            KillstreakSound.playConfiguredSound();
        }).dimensions(this.width / 2 - btnW - 56, bottomY, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.reset"), btn -> {
            KillstreakConfig.resetDefaults();
            this.clearAndInit();
        }).dimensions(this.width / 2 - 50, bottomY, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.save"), btn -> {
            applyFieldsToConfig();
            KillstreakConfig.save();
            close();
        }).dimensions(this.width / 2 + 56, bottomY, btnW, 20).build());
    }

    private TextFieldWidget addField(int x, int y, int width, String initial, int maxLength) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, width, 18, Text.empty());
        field.setMaxLength(maxLength);
        field.setText(initial == null ? "" : initial);
        addDrawableChild(field);
        return field;
    }

    private Text toggleText(String key, boolean value) {
        return Text.translatable(key).append(": ").append(Text.translatable(value ? "killstreak.on" : "killstreak.off"));
    }

    private void applyFieldsToConfig() {
        cfg.titleFormat = titleFormatField.getText();
        cfg.subtitleFormat = subtitleFormatField.getText();
        cfg.titleColor = titleColorField.getText().trim();
        cfg.subtitleColor = subtitleColorField.getText().trim();
        cfg.titleScale = parseFloat(titleScaleField.getText(), cfg.titleScale);
        cfg.subtitleScale = parseFloat(subtitleScaleField.getText(), cfg.subtitleScale);
        cfg.yOffset = parseInt(yOffsetField.getText(), cfg.yOffset);
        cfg.stayMs = parseInt(stayMsField.getText(), cfg.stayMs);
        cfg.soundSource = soundSourceField.getText().trim();
        cfg.soundVolume = parseFloat(soundVolumeField.getText(), cfg.soundVolume * 100f) / 100f;
        cfg.resetTimeoutSeconds = parseInt(timeoutField.getText(), cfg.resetTimeoutSeconds);
        cfg.sanitize();
    }

    private static float parseFloat(String s, float fallback) {
        try {
            return Float.parseFloat(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int colW = 150;
        int gap = 12;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);

        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.title_format"), leftX, 60, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.subtitle_format"), rightX, 60, 0xFFCCCCCC);

        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.title_color"), leftX, 96, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.subtitle_color"), rightX, 96, 0xFFCCCCCC);

        int titleRgb = KillstreakConfig.parseHexColor(titleColorField.getText(), 0xFF3B30);
        int subRgb = KillstreakConfig.parseHexColor(subtitleColorField.getText(), 0xFFFFFF);
        context.fill(leftX + colW - 20, 106, leftX + colW, 124, 0xFF000000 | titleRgb);
        context.fill(rightX + colW - 20, 106, rightX + colW, 124, 0xFF000000 | subRgb);

        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.title_scale"), leftX, 132, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.subtitle_scale"), rightX, 132, 0xFFCCCCCC);

        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.y_offset"), leftX, 168, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.duration"), rightX, 168, 0xFFCCCCCC);

        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.sound_volume"), rightX, 230, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.sound_source"), leftX, 266, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.reset_timeout"), leftX, 302, 0xFFCCCCCC);

        if (previewStartMs > 0L) {
            long elapsed = System.currentTimeMillis() - previewStartMs;
            String titlePreview = cfg.titleFormat.replace("{streak}", "1").replace("{kills}", "1").replace("{name}", "Grey_PodMef0m");
            String subPreview = cfg.subtitleFormat.replace("{streak}", "1").replace("{kills}", "1").replace("{name}", "Grey_PodMef0m");
            KillstreakHud.renderOverlay(context, cfg, elapsed, titlePreview, subPreview);
            if (elapsed > (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs) {
                previewStartMs = 0L;
            }
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
