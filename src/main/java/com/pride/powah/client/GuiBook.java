package com.pride.powah.client;

import com.pride.powah.Powah;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.item.Fmt;
import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Powah book without GuideME/Patchouli: reads Powah's own guidebook markdown (assets/powah/book), shows the original
 * images and fills the tier tables with this config's live numbers.
 */
public class GuiBook extends GuiScreen {
    static final class Page {
        String file, title, parent, icon;
        int position;
        final List<String> lines = new ArrayList<>();
    }

    private static Map<String, Page> PAGES;
    private static final String[] FILES = {"index.md", "generators__index.md", "generators__furnator.md", "generators__magmator.md",
            "generators__thermo_generator.md", "generators__solar_panel.md", "generators__reactor.md", "storage_transfer__index.md",
            "storage_transfer__energy_cell.md", "storage_transfer__energy_cable.md", "storage_transfer__ender_cell.md", "storage_transfer__ender_gate.md",
            "energy_blocks__index.md", "energy_blocks__energizing.md", "energy_blocks__player_transmitter.md", "energy_blocks__energy_hopper.md",
            "energy_blocks__energy_discharger.md", "items__index.md", "items__battery.md", "items__wrench.md", "items__binding_card.md",
            "items__binding_card_dim.md", "items__player_aerial_pearl.md", "items__lens_of_ender.md", "items__charged_snowball.md",
            "materials__index.md", "materials__uraninite.md", "materials__dry_ice.md"};
    private static final Pattern TAG = Pattern.compile("<(ItemLink|powah:EnergyCapacity|powah:EnergyGeneration|powah:EnergyMaxIO) id=\"([^\"]+)\" */>");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");

    private Page page;
    private final Deque<Page> history = new ArrayDeque<>();
    private int scroll, contentHeight;
    private final List<int[]> linkBoxes = new ArrayList<>();
    private final List<Page> linkTargets = new ArrayList<>();
    private int left, top, w, h;

    static synchronized Map<String, Page> pages() {
        if (PAGES != null) return PAGES;
        PAGES = new LinkedHashMap<>();
        for (String f : FILES) {
            try (InputStream in = Powah.class.getResourceAsStream("/assets/powah/book/" + f)) {
                if (in == null) continue;
                Page p = new Page();
                p.file = f;
                BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                boolean front = false;
                int n = 0;
                for (String line; (line = br.readLine()) != null; n++) {
                    if (n == 0 && line.equals("---")) { front = true; continue; }
                    if (front) {
                        if (line.equals("---")) { front = false; continue; }
                        String t = line.trim();
                        if (t.startsWith("title:")) p.title = t.substring(6).trim();
                        if (t.startsWith("parent:")) p.parent = t.substring(7).trim().replace("/", "__");
                        if (t.startsWith("icon:")) p.icon = t.substring(5).trim();
                        if (t.startsWith("position:")) try { p.position = Integer.parseInt(t.substring(9).trim()); } catch (NumberFormatException ignored) {}
                        continue;
                    }
                    p.lines.add(line);
                }
                if (p.title == null) p.title = f;
                PAGES.put(f, p);
            } catch (Exception e) {
                Powah.LOG.warn("book page {} failed", f, e);
            }
        }
        return PAGES;
    }

    public GuiBook() {
        page = pages().get("index.md");
    }

    @Override
    public void initGui() {
        w = Math.min(width - 20, 360);
        h = height - 20;
        left = (width - w) / 2;
        top = 10;
        buttonList.clear();
        buttonList.add(new GuiButton(0, left + 4, top + 4, 40, 16, "< Back"));
        buttonList.add(new GuiButton(1, left + 48, top + 4, 40, 16, "Home"));
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 0 && !history.isEmpty()) open(history.pop(), false);
        if (b.id == 1) open(pages().get("index.md"), true);
    }

    private void open(Page p, boolean push) {
        if (p == null) return;
        if (push && page != null) history.push(page);
        page = p;
        scroll = 0;
    }

    private static ItemStack stack(String id) {
        Item i = Item.getByNameOrId(id);
        return i == null ? ItemStack.EMPTY : new ItemStack(i);
    }

    private static String fill(String s) {
        Matcher m = TAG.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String id = m.group(2), out = "";
            ItemStack st = stack(id);
            Block b = Block.getBlockFromItem(st.getItem());
            if (m.group(1).equals("ItemLink")) out = st.isEmpty() ? id : st.getDisplayName();
            else if (b instanceof BlockPowah) {
                BlockPowah bp = (BlockPowah) b;
                long v = m.group(1).endsWith("Capacity") ? bp.kind.capacity(bp.tier) : m.group(1).endsWith("Generation") ? bp.kind.generation(bp.tier) : bp.kind.transfer(bp.tier);
                out = Fmt.num(v) + (m.group(1).endsWith("Capacity") ? " FE" : " FE/t");
            } else if (st.getItem() instanceof com.pride.powah.item.ItemBattery) {
                com.pride.powah.item.ItemBattery bat = (com.pride.powah.item.ItemBattery) st.getItem();
                out = m.group(1).endsWith("Capacity") ? Fmt.num(bat.capacity()) + " FE" : Fmt.num(bat.transfer()) + " FE/t";
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(out));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) scroll = Math.max(0, Math.min(Math.max(0, contentHeight - (h - 30)), scroll - Integer.signum(d) * 20));
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws java.io.IOException {
        super.mouseClicked(mx, my, button);
        for (int i = 0; i < linkBoxes.size(); i++) {
            int[] r = linkBoxes.get(i);
            if (mx >= r[0] && my >= r[1] && mx < r[2] && my < r[3]) { open(linkTargets.get(i), true); return; }
        }
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawRect(left, top, left + w, top + h, 0xF0201810);
        drawRect(left + 1, top + 1, left + w - 1, top + h - 1, 0xF02E2418);
        drawRect(left, top + 23, left + w, top + 24, 0xFF8A6A3A);
        String title = TextFormatting.GOLD + page.title;
        fontRenderer.drawStringWithShadow(title, left + w - 6 - fontRenderer.getStringWidth(title), top + 8, 0xFFFFFF);
        linkBoxes.clear();
        linkTargets.clear();
        int x0 = left + 8, y = top + 30 - scroll, maxW = w - 16, startY = y;
        net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
        int sf = sr.getScaleFactor();
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        org.lwjgl.opengl.GL11.glScissor(left * sf, (height - (top + h - 2)) * sf, w * sf, (h - 27) * sf);
        // sub page list (SubPages tag / index pages)
        boolean tableHeader = false;
        for (String raw : page.lines) {
            String line = raw.trim();
            if (line.startsWith("<SubPages")) {
                List<Page> subs = new ArrayList<>();
                for (Page p : pages().values()) if (page.file.equals(p.parent)) subs.add(p);
                subs.sort(Comparator.comparingInt(p -> p.position));
                for (Page p : subs) y = linkLine(p, x0, y, mx, my);
                continue;
            }
            if (line.startsWith("<Row") || line.startsWith("</Row")) continue;
            if (line.startsWith("<RecipesFor")) {
                Matcher m = Pattern.compile("id=\"([^\"]+)\"").matcher(line);
                if (m.find()) {
                    ItemStack st = stack(m.group(1));
                    if (!st.isEmpty()) {
                        item(st, x0, y);
                        fontRenderer.drawString(TextFormatting.GRAY + st.getDisplayName() + TextFormatting.DARK_GRAY + "  - recipe: hover + R (JEI)", x0 + 20, y + 4, 0xFFFFFF);
                        y += 18;
                    }
                }
                continue;
            }
            if (line.startsWith("![")) {
                Matcher m = Pattern.compile("\\(\\./?([^)]+)\\)").matcher(line);
                if (m.find()) {
                    String img = m.group(1);
                    img = img.substring(img.lastIndexOf('/') + 1);
                    int iw = Math.min(maxW, 412 / 2 * 3 / 2), ih = iw * 200 / 412;
                    mc.getTextureManager().bindTexture(new ResourceLocation("powah", "textures/gui/book/" + img));
                    GlStateManager.color(1, 1, 1, 1);
                    drawModalRectWithCustomSizedTexture(x0 + (maxW - iw) / 2, y, 0, 0, iw, ih, iw, ih);
                    y += ih + 6;
                }
                continue;
            }
            if (line.startsWith("|")) {
                if (line.replace("|", "").replace("-", "").replace(" ", "").isEmpty()) continue;
                String[] cells = line.substring(1, line.endsWith("|") ? line.length() - 1 : line.length()).split("\\|");
                int cw = maxW / cells.length;
                boolean header = !tableHeader;
                tableHeader = true;
                for (int c = 0; c < cells.length; c++) {
                    String t = fill(cells[c].trim());
                    t = fontRenderer.trimStringToWidth(t, cw - 4);
                    fontRenderer.drawString((header ? TextFormatting.GOLD : c == 0 ? TextFormatting.WHITE : TextFormatting.GRAY) + t, x0 + c * cw, y, 0xFFFFFF);
                }
                y += 11;
                continue;
            }
            tableHeader = false;
            if (line.isEmpty()) { y += 5; continue; }
            Matcher lm = LINK.matcher(line);
            if (line.startsWith("- ") && lm.find()) {
                Page target = pages().get(resolve(page.file, lm.group(2)));
                if (target != null) { y = linkLine(target, x0, y, mx, my); continue; }
            }
            String text = fill(line);
            int color = 0xE0E0E0;
            if (text.startsWith("#")) {
                text = TextFormatting.GOLD + "" + TextFormatting.BOLD + text.replaceFirst("^#+ *", "");
            }
            text = text.replace("**", "").replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1");
            for (String part : fontRenderer.listFormattedStringToWidth(text, maxW)) {
                fontRenderer.drawString(part, x0, y, color);
                y += 10;
            }
        }
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        contentHeight = y + scroll - startY;
        super.drawScreen(mx, my, pt);
    }

    private static String resolve(String from, String rel) {
        String dir = from.contains("__") ? from.substring(0, from.indexOf("__")) : "";
        rel = rel.replace("./", "");
        if (rel.startsWith("../")) return rel.substring(3).replace("/", "__");
        if (rel.contains("/")) return rel.replace("/", "__");
        return dir.isEmpty() ? rel : dir + "__" + rel;
    }

    private int linkLine(Page p, int x, int y, int mx, int my) {
        ItemStack ic = p.icon == null ? ItemStack.EMPTY : stack(p.icon);
        if (!ic.isEmpty()) item(ic, x, y);
        boolean hover = mx >= x && mx < x + 250 && my >= y && my < y + 17 && my > top + 24;
        fontRenderer.drawString((hover ? TextFormatting.YELLOW : TextFormatting.AQUA) + "▸ " + p.title, x + 20, y + 4, 0xFFFFFF);
        linkBoxes.add(new int[]{x, Math.max(y, top + 24), x + 250, y + 17});
        linkTargets.add(p);
        return y + 18;
    }

    private void item(ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
