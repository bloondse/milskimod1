package pl.milskimod;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class Menu extends Screen {
    private static final String[] TABS = {"Widok", "PvP", "HUD"};
    private static final int[][] ITEMS = {{0, 1, 2}, {3, 4}, {5}};
    private static final String[] DESC = {"Linie do graczy", "Skrzynie przez ściany",
            "Diaxy i debris", "HP nad głowami", "Zbroja po hicie", "Totemy i alarm zbroi"};
    private static final int W = 310, H = 190, ACCENT = 0xFF8B5CF6;
    private static int tab;
    private final float[] anim = new float[MilskiMod.NAMES.length];
    private int px, py;

    public Menu() {
        super(Text.literal("milskimod"));
        for (int i = 0; i < anim.length; i++) anim[i] = MilskiMod.on[i] ? 1 : 0;
    }

    @Override
    protected void init() {
        px = (width - W) / 2;
        py = (height - H) / 2;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fillGradient(0, 0, width, height, 0x90100820, 0xD0050310);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        round(ctx, px - 1, py - 1, W + 2, H + 2, 0xFF3B2A66);
        round(ctx, px, py, W, H, 0xF512101C);
        ctx.fillGradient(px + 2, py + 1, px + W - 2, py + 3, ACCENT, 0xFFEC4899);
        ctx.drawTextWithShadow(textRenderer, "§lMILSKI§r§dmod", px + 12, py + 12, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "v2.0", px + W - 32, py + 12, 0xFF6B6685);
        ctx.fill(px + 10, py + 27, px + W - 10, py + 28, 0xFF2A2540);

        for (int i = 0; i < TABS.length; i++) {
            int y = py + 36 + i * 26;
            boolean hover = inside(mx, my, px + 8, y, 66, 22);
            if (i == tab || hover) round(ctx, px + 8, y, 66, 22, i == tab ? ACCENT : 0xFF221D35);
            ctx.drawTextWithShadow(textRenderer, TABS[i], px + 18, y + 7, i == tab ? 0xFFFFFFFF : 0xFFA5A0BD);
        }

        for (int row = 0; row < ITEMS[tab].length; row++) {
            int n = ITEMS[tab][row], x = px + 82, y = py + 36 + row * 40;
            boolean hover = inside(mx, my, x, y, 218, 34);
            round(ctx, x, y, 218, 34, hover ? 0xFF262040 : 0xFF1B1729);
            if (MilskiMod.on[n]) ctx.fill(x, y + 6, x + 2, y + 28, ACCENT);
            ctx.drawTextWithShadow(textRenderer, MilskiMod.NAMES[n], x + 10, y + 7, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, DESC[n], x + 10, y + 19, 0xFF7C769A);

            anim[n] += ((MilskiMod.on[n] ? 1 : 0) - anim[n]) * Math.min(1, delta * 0.6f);
            int sx = x + 182, sy = y + 11;
            round(ctx, sx, sy, 26, 12, MilskiMod.on[n] ? ACCENT : 0xFF3A3552);
            round(ctx, sx + 2 + Math.round(anim[n] * 14), sy + 2, 8, 8, 0xFFFFFFFF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "K / ESC zamyka", px + W / 2, py + H - 14, 0xFF55506E);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return false;
        double mx = click.x(), my = click.y();
        for (int i = 0; i < TABS.length; i++)
            if (inside(mx, my, px + 8, py + 36 + i * 26, 66, 22)) {
                tab = i;
                click();
                return true;
            }
        for (int row = 0; row < ITEMS[tab].length; row++)
            if (inside(mx, my, px + 82, py + 36 + row * 40, 218, 34)) {
                int n = ITEMS[tab][row];
                MilskiMod.on[n] = !MilskiMod.on[n];
                MilskiMod.save();
                click();
                return true;
            }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        if (input.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_K) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    private void click() {
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    @Override
    public boolean shouldPause() { return false; }
}
