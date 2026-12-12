package com.example.flyvisuals.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class FlyVisualsClient implements ClientModInitializer {

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.MISC;

    // ===== 22 ЭФФЕКТА СЛЕДА =====
    private static final SimpleParticleType[] PARTICLES = {
            ParticleTypes.CLOUD, ParticleTypes.FLAME, ParticleTypes.END_ROD,
            ParticleTypes.GLOW, ParticleTypes.HEART, ParticleTypes.DRAGON_BREATH,
            ParticleTypes.BUBBLE, ParticleTypes.SNOWFLAKE, ParticleTypes.DOLPHIN,
            ParticleTypes.ELECTRIC_SPARK, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.WITCH,
            ParticleTypes.TOTEM_OF_UNDYING, ParticleTypes.ENCHANT, ParticleTypes.HAPPY_VILLAGER,
            ParticleTypes.NOTE, ParticleTypes.PORTAL, ParticleTypes.CRIT,
            ParticleTypes.ASH, ParticleTypes.CAMPFIRE_COSY_SMOKE, ParticleTypes.FIREWORK,
            ParticleTypes.WAX_OFF
    };

    private static final String[] PARTICLE_NAMES = {
            "Облака", "Огонь", "Звёздочки", "Светлячки", "Сердечки",
            "Драконье дыхание", "Пузыри", "Снежинки", "Брызги", "Искры",
            "Голубой огонь", "Ведьмин дым", "Тотем", "Чары", "Зелёные искры",
            "Нотки", "Портал", "Криты", "Пепел", "Дым костра", "Фейерверк", "Воск"
    };

    private static final boolean[] HEAVY = {
            false, false, false, false, false,
            true, false, false, false, true,
            false, true, false, false, false,
            false, true, false, true, true,
            true, false
    };

    private static final String[] SHAPE_NAMES = {"Облако", "Линия", "Спираль"};

    private static boolean hudEnabled = true;
    private static boolean trailEnabled = false;
    private static boolean alwaysMode = false;
    private static boolean jumpCirclesEnabled = true;
    private static boolean elytraSwapEnabled = true;
    private static boolean fpsBoost = false;
    private static int particleIndex = 0;
    private static int trailShape = 0;
    private static boolean wasOnGround = true;

    private static LivingEntity target;
    private static long targetHitTime = 0;

    private KeyMapping toggleHudKey;
    private KeyMapping toggleTrailKey;
    private KeyMapping cycleParticleKey;
    private KeyMapping cycleShapeKey;
    private KeyMapping toggleAlwaysKey;
    private KeyMapping toggleJumpKey;
    private KeyMapping toggleSwapKey;
    private KeyMapping toggleFpsKey;
    private KeyMapping helpKey;

    @Override
    public void onInitializeClient() {
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.hud", GLFW.GLFW_KEY_C, CATEGORY));
        toggleTrailKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.trail", GLFW.GLFW_KEY_V, CATEGORY));
        cycleParticleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.particle", GLFW.GLFW_KEY_B, CATEGORY));
        cycleShapeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.shape", GLFW.GLFW_KEY_G, CATEGORY));
        toggleAlwaysKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.always", GLFW.GLFW_KEY_X, CATEGORY));
        toggleJumpKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.jump", GLFW.GLFW_KEY_J, CATEGORY));
        toggleSwapKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.swap", GLFW.GLFW_KEY_U, CATEGORY));
        toggleFpsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.fps", GLFW.GLFW_KEY_R, CATEGORY));
        helpKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.flyvisuals.help", GLFW.GLFW_KEY_H, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        HudRenderCallback.EVENT.register((graphics, delta) -> drawHud(graphics));

        // ===== ЧАСТИЦЫ ПРИ УДАРЕ + ЗАПОМИНАНИЕ ЦЕЛИ =====
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClientSide()) return InteractionResult.PASS;
            if (!(entity instanceof LivingEntity living)) return InteractionResult.PASS;

            target = living;
            targetHitTime = System.currentTimeMillis();

            boolean crit = player.fallDistance > 0.0f && !player.onGround();
            SimpleParticleType p = crit ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT;
            for (int i = 0; i < 10; i++) {
                double ox = (player.getRandom().nextDouble() - 0.5) * 1.2;
                double oy = living.getBbHeight() * 0.5 + (player.getRandom().nextDouble() - 0.5) * 0.6;
                double oz = (player.getRandom().nextDouble() - 0.5) * 1.2;
                world.addParticle(p,
                        living.getX() + ox, living.getY() + oy, living.getZ() + oz,
                        0.0, 0.05, 0.0);
            }
            return InteractionResult.PASS;
        });
    }

    private void onTick(Minecraft mc) {
        while (toggleHudKey.consumeClick()) hudEnabled = !hudEnabled;

        while (toggleTrailKey.consumeClick()) {
            trailEnabled = !trailEnabled;
            say(mc, trailEnabled ? "§aFly Visuals: след ВКЛЮЧЁН" : "§cFly Visuals: след ВЫКЛЮЧЕН");
        }
        while (cycleParticleKey.consumeClick()) {
            particleIndex = (particleIndex + 1) % PARTICLES.length;
            say(mc, "§eFly Visuals: эффект — " + PARTICLE_NAMES[particleIndex]
                    + (HEAVY[particleIndex] ? " §7(тяжёлый, рисую реже)" : ""));
        }
        while (cycleShapeKey.consumeClick()) {
            trailShape = (trailShape + 1) % SHAPE_NAMES.length;
            say(mc, "§bFly Visuals: форма следа — " + SHAPE_NAMES[trailShape]);
        }
        while (toggleAlwaysKey.consumeClick()) {
            alwaysMode = !alwaysMode;
            say(mc, alwaysMode ? "§aFly Visuals: режим «всегда» ВКЛЮЧЁН (частицы даже на земле)"
                               : "§7Fly Visuals: режим «всегда» ВЫКЛЮЧЕН");
        }
        while (toggleJumpKey.consumeClick()) {
            jumpCirclesEnabled = !jumpCirclesEnabled;
            say(mc, jumpCirclesEnabled ? "§aFly Visuals: круги при прыжке ВКЛЮЧЕНЫ"
                                       : "§cFly Visuals: круги при прыжке ВЫКЛЮЧЕНЫ");
        }
        while (toggleSwapKey.consumeClick()) {
            elytraSwapEnabled = !elytraSwapEnabled;
            say(mc, elytraSwapEnabled ? "§aFly Visuals: элитра-свап ВКЛЮЧЁН"
                                      : "§cFly Visuals: элитра-свап ВЫКЛЮЧЕН");
        }
        while (toggleFpsKey.consumeClick()) {
            fpsBoost = !fpsBoost;
            say(mc, fpsBoost ? "§aFly Visuals: FPS Boost ВКЛЮЧЁН (экономный режим)"
                             : "§cFly Visuals: FPS Boost ВЫКЛЮЧЕН");
        }
        while (helpKey.consumeClick()) {
            say(mc, "§6=== Fly Visuals — справка ===");
            say(mc, "§fC §7— HUD   §fV §7— след   §fB §7— эффект (22)   §fG §7— форма следа");
            say(mc, "§fX §7— режим «всегда»   §fJ §7— круги прыжка   §fU §7— элитра-свап");
            say(mc, "§fR §7— FPS Boost   §fH §7— эта справка");
        }

        if (mc.player == null || mc.level == null) return;

        // ===== ЭЛИТРА-СВАП =====
        if (elytraSwapEnabled && mc.player.isFallFlying() && mc.player.tickCount % 10 == 0) {
            ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            if (!chest.isEmpty() && chest.getItem() instanceof ElytraItem
                    && chest.getDamageValue() >= chest.getMaxDamage() - 3) {
                var inv = mc.player.getInventory();
                for (int i = 0; i < 9; i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.getItem() instanceof ElytraItem
                            && s.getDamageValue() < s.getMaxDamage() - 3) {
                        mc.gameMode.handleInventoryMouseClick(
                                mc.player.inventoryMenu.containerId,
                                6, i, ClickType.SWAP, mc.player);
                        say(mc, "§aFly Visuals: элитра заменена (хотбар, слот " + (i + 1) + ")");
                        break;
                    }
                }
            }
        }

        // ===== КРУГИ ПРИ ПРЫЖКЕ =====
        boolean onGroundNow = mc.player.onGround();
        if (jumpCirclesEnabled && !fpsBoost && !onGroundNow && wasOnGround) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI * 2.0 / 16.0;
                mc.level.addParticle(ParticleTypes.CLOUD,
                        mc.player.getX() + Math.cos(a) * 0.7,
                        mc.player.getY() + 0.1,
                        mc.player.getZ() + Math.sin(a) * 0.7,
                        0.0, 0.02, 0.0);
            }
        }
        wasOnGround = onGroundNow;

        // ===== СЛЕД =====
        boolean flying = mc.player.isFallFlying() || mc.player.getAbilities().flying;
        if (!trailEnabled || (!flying && !alwaysMode)) return;

        boolean heavy = HEAVY[particleIndex];
        if (fpsBoost) {
            if (heavy) return;
            if (mc.player.tickCount % 6 != 0) return;
        } else {
            if (mc.player.tickCount % 3 != 0) return;
            if (heavy && mc.player.tickCount % 9 != 0) return;
        }

        double x = mc.player.getX();
        double y = mc.player.getY() - 0.4;
        double z = mc.player.getZ();
        double vx = mc.player.getDeltaMovement().x;
        double vy = mc.player.getDeltaMovement().y;
        double vz = mc.player.getDeltaMovement().z;
        int count = (heavy || fpsBoost) ? 2 : 4;

        if (trailShape == 1) {
            // ЛИНИЯ: ровный шлейф позади
            double len = Math.sqrt(vx * vx + vz * vz);
            if (len < 0.01) len = 1.0;
            double bx = -vx / len, bz = -vz / len;
            for (int i = 1; i <= 3; i++) {
                double t = i * 0.8;
                mc.level.addParticle(PARTICLES[particleIndex],
                        x + bx * t, y, z + bz * t, bx * 0.2, -0.02, bz * 0.2);
            }
        } else if (trailShape == 2) {
            // СПИРАЛЬ: кольцо вокруг игрока
            double ang = (mc.player.tickCount % 20) * (Math.PI * 2.0 / 20.0);
            double r = 0.9;
            for (int i = 0; i < count; i++) {
                double a = ang + i * (Math.PI * 2.0 / count);
                mc.level.addParticle(PARTICLES[particleIndex],
                        x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.0, 0.02, 0.0);
            }
        } else {
            // ОБЛАКО: разброс вокруг
            for (int i = 0; i < count; i++) {
                double ox = (mc.player.getRandom().nextDouble() - 0.5) * 0.8;
                double oz = (mc.player.getRandom().nextDouble() - 0.5) * 0.8;
                double oy = (mc.player.getRandom().nextDouble() - 0.5) * 0.4;
                mc.level.addParticle(PARTICLES[particleIndex],
                        x + ox, y + oy, z + oz, -vx * 2.0, -vy * 0.5, -vz * 2.0);
            }
        }
    }

    private void drawHud(GuiGraphics g) {
        if (!hudEnabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.font == null) return;

        long time = System.currentTimeMillis();
        float hue = (time % 2000L) / 2000.0f;
        int rainbow = java.awt.Color.HSBtoRGB(hue, 0.8f, 1.0f) | 0xFF000000;
        int gray = 0xFFAAAAAA;
        int red = 0xFFFF5555;
        int orange = 0xFFFFAA55;

        int x = 4, y = 4;
        g.drawString(mc.font, "Fly Visuals", x, y, rainbow); y += 12;
        g.drawString(mc.font, "FPS: " + mc.getFps(), x, y, gray); y += 12;

        double sp = Math.sqrt(mc.player.getDeltaMovement().horizontalDistanceSqr()) * 20.0;
        double spV = mc.player.getDeltaMovement().y * 20.0;
        g.drawString(mc.font, String.format("Скорость: %.1f м/с (%.1f верт.)", sp, spV), x, y, gray); y += 12;

        g.drawString(mc.font, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                + " " + mc.player.getBlockZ(), x, y, gray); y += 12;

        g.drawString(mc.font, "Сторона: " + mc.player.getDirection().getName(), x, y, gray); y += 12;

        String biome = mc.level.getBiome(mc.player.blockPosition())
                .unwrapKey().map(k -> k.location().getPath()).orElse("-");
        g.drawString(mc.font, "Биом: " + biome, x, y, gray); y += 12;

        if (mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            int ping = (info != null) ? info.getLatency() : 0;
            g.drawString(mc.font, "Пинг: " + ping + " мс", x, y, gray); y += 12;
        }
        String server = (mc.getCurrentServer() != null) ? mc.getCurrentServer().ip : "одиночная игра";
        g.drawString(mc.font, "Сервер: " + server, x, y, gray); y += 12;

        g.drawString(mc.font, "Здоровье: " + (int) mc.player.getHealth() + " HP", x, y, gray); y += 12;
        g.drawString(mc.font, "Голод: " + mc.player.getFoodData().getFoodLevel() + "/20", x, y, gray); y += 12;
        g.drawString(mc.font, "Броня: " + mc.player.getArmorValue(), x, y, gray); y += 12;

        long dayT = mc.level.getDayTime() % 24000L;
        int hh = (int) ((dayT / 1000L + 6) % 24);
        int mm = (int) (dayT % 1000L * 60 / 1000);
        g.drawString(mc.font, String.format("Время: %02d:%02d", hh, mm), x, y, gray); y += 12;

        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
        g.drawString(mc.font, "RAM: " + used + "/" + (rt.maxMemory() / 1048576L) + " МБ", x, y, gray); y += 12;

        if (target != null && target.isAlive() && time - targetHitTime < 5000) {
            g.drawString(mc.font, "Цель: " + target.getName().getString(), x, y, red); y += 12;
            g.drawString(mc.font, "HP цели: " + String.format("%.1f", target.getHealth())
                    + "/" + (int) target.getMaxHealth()
                    + "  Броня: " + target.getArmorValue(), x, y, orange); y += 12;
            g.drawString(mc.font, String.format("Дистанция: %.1f м", mc.player.distanceTo(target)),
                    x, y, orange); y += 12;
        }

        g.drawString(mc.font, "Эффект: " + PARTICLE_NAMES[particleIndex]
                + (trailEnabled ? "" : " (выкл)"), x, y, gray); y += 12;
        g.drawString(mc.font, "Форма: " + SHAPE_NAMES[trailShape]
                + (alwaysMode ? " [всегда]" : "")
                + (fpsBoost ? " [FPS+]" : ""), x, y, gray); y += 12;

        g.drawString(mc.font, "[C]HUD [V]след [B]эффект [G]форма [X]всегда [J]круги [U]свап [R]FPS [H]",
                x, y, 0xFF888888);
    }

    private void say(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), false);
    }
}
