package sandikcubuklari;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class SandikCubuklari implements ClientModInitializer {

    private static final int SARI = 0xFFFFFF00;
    private static final int MOR = 0xFFAA00FF;
    private static final int KIRMIZI = 0xFFFF0000;
    private static final int MAX_CIZGI = 48;

    private record Hedef(Vec3 pos, int renk) {}

    private static volatile List<Hedef> hedefler = new ArrayList<>();
    private int sayac = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tara);
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("sandikcubuklari", "cizgiler"),
                (graphics, deltaTracker) -> ciz(graphics));
    }

    private void tara(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            hedefler = new ArrayList<>();
            return;
        }
        if (++sayac < 20) return;
        sayac = 0;

        List<Hedef> yeni = new ArrayList<>();
        int pcx = mc.player.blockPosition().getX() >> 4;
        int pcz = mc.player.blockPosition().getZ() >> 4;
        int r = Math.max(mc.options.getEffectiveRenderDistance(), 2) + 2;

        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
                    BlockEntity be = e.getValue();
                    int renk;
                    if (be instanceof EnderChestBlockEntity) renk = KIRMIZI;
                    else if (be instanceof ShulkerBoxBlockEntity) renk = MOR;
                    else if (be instanceof ChestBlockEntity) renk = SARI;
                    else continue;
                    BlockPos p = e.getKey();
                    yeni.add(new Hedef(new Vec3(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5), renk));
                }
            }
        }
        hedefler = yeni;
    }

    private void ciz(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        List<Hedef> liste = hedefler;
        if (liste.isEmpty()) return;

        int w = g.guiWidth();
        int h = g.guiHeight();
        double cx = w / 2.0;
        double cy = h / 2.0;
        double sx = cx + 8;
        double sy = cy;

        Vec3 goz = mc.player.getEyePosition();
        double yaw = Math.toRadians(mc.player.getYRot());
        double pitch = Math.toRadians(mc.player.getXRot());
        Vec3 ileri = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 sag = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 yukari = sag.cross(ileri);
        double fov = Math.toRadians(mc.options.fov().get());
        double f = (h / 2.0) / Math.tan(fov / 2.0);

        List<Hedef> yakin = new ArrayList<>(liste);
        yakin.sort(Comparator.comparingDouble(t -> t.pos().distanceToSqr(goz)));
        int n = Math.min(MAX_CIZGI, yakin.size());

        for (int i = 0; i < n; i++) {
            Hedef t = yakin.get(i);
            Vec3 d = t.pos().subtract(goz);
            double x = d.dot(sag);
            double y = d.dot(yukari);
            double z = d.dot(ileri);

            double ex;
            double ey;
            if (z > 0.1) {
                ex = cx + f * x / z;
                ey = cy - f * y / z;
            } else {
                double len = Math.max(Math.hypot(x, y), 1e-6);
                ex = cx - (x / len) * 10000;
                ey = cy + (y / len) * 10000;
            }

            double dx = ex - sx;
            double dy = ey - sy;
            double k = 1.0;
            if (ex < 0) k = Math.min(k, (0 - sx) / dx);
            if (ex > w) k = Math.min(k, (w - sx) / dx);
            if (ey < 0) k = Math.min(k, (0 - sy) / dy);
            if (ey > h) k = Math.min(k, (h - sy) / dy);
            if (k < 0) continue;
            ex = sx + dx * k;
            ey = sy + dy * k;

            cizgi(g, (int) sx, (int) sy, (int) ex, (int) ey, t.renk());
        }
    }

    private static void cizgi(GuiGraphics g, int x0, int y0, int x1, int y1, int renk) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int guvenlik = 4000;
        while (guvenlik-- > 0) {
            g.fill(x0, y0, x0 + 1, y0 + 1, renk);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }
}
