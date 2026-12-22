package pl.milskimod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.world.debug.gizmo.TextGizmo;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class MilskiMod implements ClientModInitializer {
    static final String[] NAMES = {"Tracery", "Chest ESP", "X-ray", "Serca",
            "Set po uderzeniu", "HUD"};
    static final boolean[] on = new boolean[NAMES.length];
    static final long SHOW_MS = 8000; // jak długo widać set po hicie

    static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final Map<UUID, Long> hits = new HashMap<>();
    private final List<BlockPos> ores = new ArrayList<>();
    private int ticks;

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("milskimod", "main"));
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Otwórz milskimod", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new Menu());
            if (++ticks % 40 == 0) scan(mc);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof PlayerEntity)
                hits.put(entity.getUuid(), System.currentTimeMillis());
            return ActionResult.PASS;
        });

        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(this::renderWorld);
        HudElementRegistry.addLast(Identifier.of("milskimod", "hud"), (ctx, counter) -> renderHud(ctx));
    }

    private void scan(MinecraftClient mc) {
        ores.clear();
        if (!on[2] || mc.world == null || mc.player == null) return;
        BlockPos p = mc.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(p.add(-24, -24, -24), p.add(24, 24, 24))) {
            BlockState s = mc.world.getBlockState(pos);
            if (s.isOf(Blocks.DIAMOND_ORE) || s.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
                    || s.isOf(Blocks.ANCIENT_DEBRIS)) ores.add(pos.toImmutable());
        }
    }

    private void renderWorld(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d c = cam.getCameraPos();
        float delta = mc.getRenderTickCounter().getTickProgress(false);

        if (on[0]) {
            Vec3d start = c.add(Vec3d.fromPolar(cam.getPitch(), cam.getYaw()));
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                GizmoDrawing.line(start, p.getLerpedPos(delta).add(0, 1, 0), 0xFFFF4040).ignoreOcclusion();
            }
        }
        if (on[1]) {
            int r = mc.options.getClampedViewDistance();
            ChunkPos here = mc.player.getChunkPos();
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                var chunk = mc.world.getChunkManager().getWorldChunk(here.x + x, here.z + z);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                            || be instanceof ShulkerBoxBlockEntity || be instanceof EnderChestBlockEntity)
                        box(be.getPos(), 0xFFFFAA00);
                }
            }
        }
        if (on[2]) for (BlockPos pos : ores) box(pos, 0xFF40FFFF);

        long now = System.currentTimeMillis();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            List<String> lines = new ArrayList<>();
            Long hit = hits.get(p.getUuid());
            if (on[4] && hit != null && now - hit < SHOW_MS) {
                for (EquipmentSlot slot : ARMOR) {
                    ItemStack s = p.getEquippedStack(slot);
                    if (s.isEmpty() || !s.isDamageable()) continue;
                    int pct = 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage();
                    int bars = Math.max(1, pct / 10);
                    lines.add(s.getName().getString() + " " + "|".repeat(bars)
                            + ".".repeat(10 - bars) + " " + pct + "%");
                }
            }
            if (on[3]) lines.add("❤ " + String.format("%.1f", p.getHealth() / 2)
                    + (p.getAbsorptionAmount() > 0 ? " +" + String.format("%.1f", p.getAbsorptionAmount() / 2) : ""));
            if (lines.isEmpty()) continue;

            Vec3d top = p.getLerpedPos(delta).add(0, p.getHeight() + 0.8, 0);
            float k = (float) Math.max(1, top.distanceTo(c) / 10);
            for (int i = 0; i < lines.size(); i++) {
                int color = lines.get(i).startsWith("❤") ? 0xFFFF5555 : 0xFFFFFFFF;
                GizmoDrawing.text(lines.get(i), top.add(0, 0.22 * k * (lines.size() - 1 - i), 0),
                        TextGizmo.Style.centered(color).scaled(0.4f * k)).ignoreOcclusion();
            }
        }
    }

    private void renderHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!on[5] || mc.player == null) return;
        int totems = mc.player.getInventory().count(Items.TOTEM_OF_UNDYING);
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) totems = Math.max(totems, 1);
        Menu.round(ctx, 4, 4, 92, 30, 0xC012101C);
        ctx.fill(4, 7, 6, 31, 0xFF8B5CF6);
        ctx.drawTextWithShadow(mc.textRenderer, "§lMILSKI§r§dmod", 11, 9, 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, "Totemy: " + totems, 11, 21, totems > 1 ? 0xFF55FF55 : 0xFFFF5555);
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = mc.player.getEquippedStack(slot);
            if (s.isDamageable() && s.getDamage() > s.getMaxDamage() * 0.8) {
                ctx.drawTextWithShadow(mc.textRenderer, "UWAGA: zbroja zaraz pęknie!", 5, 38, 0xFFFF5555);
                break;
            }
        }
    }

    private static java.nio.file.Path config() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("milskimod.txt");
    }

    static void save() {
        StringBuilder b = new StringBuilder();
        for (boolean v : on) b.append(v ? '1' : '0');
        try { java.nio.file.Files.writeString(config(), b); }
        catch (java.io.IOException e) { e.printStackTrace(); }
    }

    private static void load() {
        try {
            String t = java.nio.file.Files.readString(config());
            for (int i = 0; i < on.length && i < t.length(); i++) on[i] = t.charAt(i) == '1';
        } catch (java.io.IOException ignored) { } // pierwsze uruchomienie
    }

    private static void box(BlockPos pos, int color) {
        GizmoDrawing.box(pos, DrawStyle.stroked(color)).ignoreOcclusion();
    }
}
