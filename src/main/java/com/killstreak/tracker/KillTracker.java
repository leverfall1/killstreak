package com.killstreak.tracker;

import com.killstreak.audio.KillstreakSound;
import com.killstreak.config.KillstreakConfig;
import com.killstreak.hud.KillstreakHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class KillTracker {
    private static final long TRACK_EXPIRY_MS = 10_000L;

    private static final Pattern[] KILL_MESSAGE_PATTERNS = new Pattern[]{
            Pattern.compile("^([A-Za-z0-9_]{2,16}) was (?:slain|shot|killed|pummeled|blown up|impaled|squished) by ([A-Za-z0-9_]{2,16})"),
            Pattern.compile("^([A-Za-z0-9_]{2,16}) (?:tried to swim in lava|fell|hit the ground too hard|drowned|walked into fire|suffocated|was doomed to fall).*? (?:to escape|whilst trying to escape|by|because of) ([A-Za-z0-9_]{2,16})"),
            Pattern.compile("^([A-Za-z0-9_]{2,16}) был(?:а)? убит(?:а)? (?:игроком )?([A-Za-z0-9_]{2,16})"),
            Pattern.compile("^([A-Za-z0-9_]{2,16}) застрелен(?:а)? ([A-Za-z0-9_]{2,16})")
    };

    private static final Map<Integer, TrackedTarget> trackedTargets = new HashMap<>();
    private static final Map<String, Long> recentChatKills = new HashMap<>();

    private static int streak = 0;
    private static long lastKillTimeMs = 0L;
    private static boolean wasPlayerDead = false;

    private record TrackedTarget(String name, boolean isPlayer, boolean isHostile, long attackedAtMs) {
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && entity instanceof LivingEntity) {
                trackEntity(entity);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(KillTracker::onClientTick);

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                checkKillMessage(message);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            trackedTargets.clear();
            recentChatKills.clear();
            streak = 0;
            wasPlayerDead = false;
        });
    }

    private static void trackEntity(Entity entity) {
        if (entity == MinecraftClient.getInstance().player) {
            return;
        }
        String name = entity.getName().getString();
        boolean isPlayer = entity instanceof PlayerEntity;
        boolean isHostile = entity instanceof HostileEntity;
        trackedTargets.put(entity.getId(), new TrackedTarget(name, isPlayer, isHostile, System.currentTimeMillis()));
    }

    private static void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            return;
        }

        KillstreakConfig cfg = KillstreakConfig.get();

        boolean isDead = client.player.isDead() || client.player.getHealth() <= 0.0f;
        if (isDead && !wasPlayerDead && cfg.resetOnDeath) {
            streak = 0;
        }
        wasPlayerDead = isDead;

        if (cfg.resetTimeoutSeconds > 0 && streak > 0) {
            if (System.currentTimeMillis() - lastKillTimeMs > cfg.resetTimeoutSeconds * 1000L) {
                streak = 0;
            }
        }

        long now = System.currentTimeMillis();

        recentChatKills.entrySet().removeIf(e -> now - e.getValue() > 4000L);

        Iterator<Map.Entry<Integer, TrackedTarget>> it = trackedTargets.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, TrackedTarget> entry = it.next();
            TrackedTarget target = entry.getValue();
            if (now - target.attackedAtMs() > TRACK_EXPIRY_MS) {
                it.remove();
                continue;
            }
            Entity entity = client.world.getEntityById(entry.getKey());
            if (entity instanceof LivingEntity living && (living.isDead() || !living.isAlive() || living.getHealth() <= 0.0f)) {
                it.remove();
                if (matchesTargetMode(cfg.targetMode, target.isPlayer(), target.isHostile())) {
                    if (!recentChatKills.containsKey(target.name().toLowerCase())) {
                        recentChatKills.put(target.name().toLowerCase(), now);
                        triggerKill(target.name());
                    }
                }
            }
        }
    }

    private static void checkKillMessage(Text message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        KillstreakConfig cfg = KillstreakConfig.get();
        if (!cfg.enabled) {
            return;
        }
        String raw = message.getString().trim();
        String selfName = client.player.getName().getString();
        long now = System.currentTimeMillis();

        for (Pattern pattern : KILL_MESSAGE_PATTERNS) {
            Matcher matcher = pattern.matcher(raw);
            if (matcher.find()) {
                String victim = matcher.group(1);
                String killer = matcher.group(2);
                if (killer.equalsIgnoreCase(selfName) && !victim.equalsIgnoreCase(selfName)) {
                    if (!recentChatKills.containsKey(victim.toLowerCase())) {
                        recentChatKills.put(victim.toLowerCase(), now);
                        triggerKill(victim);
                    }
                    return;
                }
            }
        }
    }

    private static boolean matchesTargetMode(KillstreakConfig.TargetMode mode, boolean isPlayer, boolean isHostile) {
        return switch (mode) {
            case PLAYERS -> isPlayer;
            case HOSTILE -> isPlayer || isHostile;
            case ALL -> true;
        };
    }

    public static void triggerKill(String victimName) {
        KillstreakConfig cfg = KillstreakConfig.get();
        if (!cfg.enabled) {
            return;
        }
        long now = System.currentTimeMillis();
        if (cfg.resetTimeoutSeconds > 0 && now - lastKillTimeMs > cfg.resetTimeoutSeconds * 1000L) {
            streak = 0;
        }
        streak++;
        lastKillTimeMs = now;

        String title = format(cfg.titleFormat, streak, victimName);
        String subtitle = format(cfg.subtitleFormat, streak, victimName);

        KillstreakHud.show(title, subtitle);
        KillstreakSound.playConfiguredSound();
    }

    public static void triggerPreview(KillstreakConfig cfg, String victimName) {
        String title = format(cfg.titleFormat, 1, victimName);
        String subtitle = format(cfg.subtitleFormat, 1, victimName);
        KillstreakHud.show(title, subtitle);
        KillstreakSound.playConfiguredSound();
    }

    private static String format(String template, int currentStreak, String victimName) {
        if (template == null) return "";
        return template
                .replace("{streak}", String.valueOf(currentStreak))
                .replace("{kills}", String.valueOf(currentStreak))
                .replace("{name}", victimName == null ? "" : victimName);
    }

    public static int getStreak() {
        return streak;
    }

    public static void resetStreak() {
        streak = 0;
    }
}
