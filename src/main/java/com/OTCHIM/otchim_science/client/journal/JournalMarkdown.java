package com.OTCHIM.otchim_science.client.journal;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight markdown renderer for Research Journal entries (2.5.0).
 *
 * <p>Supported syntax:
 * <ul>
 *   <li>{@code # }, {@code ## }, {@code ### } — headings;</li>
 *   <li>{@code **bold**}, {@code *italic*}, {@code __underline__}, {@code ~~strike~~}, {@code `code`};</li>
 *   <li>{@code [color=#RRGGBB]colored text[/color]} — colored text;</li>
 *   <li>{@code - item} / {@code * item} — bullet lists;</li>
 *   <li>{@code > quote} — quotes;</li>
 *   <li>{@code ---} — horizontal separator;</li>
 *   <li>{@code ![caption](namespace:path/to/texture)} — image from
 *       {@code assets/<namespace>/textures/<path>.png}; optional {@code width=NN}
 *       inside the parentheses, e.g. {@code ![alt](otchim_science:gui/journal/pic.png width=80)}.</li>
 * </ul>
 */
public final class JournalMarkdown {
    public static final int INK = 0x2B1C10;
    public static final int HEADING_1 = 0x5A1A0E;
    public static final int HEADING_2 = 0x6B2C12;
    public static final int HEADING_3 = 0x6B2C12;
    public static final int RULE = 0x8A6A45;
    public static final int QUOTE = 0x5B4A33;
    public static final int CODE = 0x7A2E1D;
    public static final int BULLET = 0x5A1A0E;

    private static final int TYPE_TEXT = 0;
    private static final int TYPE_IMAGE = 1;
    private static final int TYPE_RULE = 2;

    private static final Pattern IMAGE_PATTERN = Pattern.compile("^!\\[(.*?)]\\((.+?)\\)$");
    private static final Pattern WIDTH_PATTERN = Pattern.compile("width=(\\d+)");

    private JournalMarkdown() {
    }

    public record Element(int type, int y, int height, int xOffset, Component text, ResourceLocation image,
                          int imgW, int imgH, int drawW, int drawH, String caption, int color) {
    }

    public static final class Layout {
        public final List<Element> elements;
        public final int height;

        public Layout(List<Element> elements, int height) {
            this.elements = elements;
            this.height = height;
        }
    }

    private record Span(String text, Style style) {
    }

    private record Piece(String text, Style style) {
    }

    private record Word(List<Piece> pieces) {
    }

    private record LinePart(Component component, int indent) {
    }

    // ------------------------------------------------------------------ public entry points

    public static Layout layout(Font font, String markdown, int maxWidth) {
        List<Element> out = new ArrayList<>();
        if (markdown == null) {
            markdown = "";
        }
        String normalized = markdown.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n", -1);
        Style base = Style.EMPTY.withColor(TextColor.fromRgb(INK));
        int y = 0;
        int i = 0;

        while (i < lines.length) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                y += 4;
                i++;
                continue;
            }
            if (line.equals("---") || line.equals("***") || line.equals("___")) {
                out.add(rule(y + 2, RULE));
                y += 8;
                i++;
                continue;
            }

            Matcher image = IMAGE_PATTERN.matcher(line);
            if (image.matches()) {
                String caption = image.group(1).trim();
                String spec = image.group(2).trim();
                String path = spec;
                Integer forcedWidth = null;
                Matcher wm = WIDTH_PATTERN.matcher(spec);
                if (wm.find()) {
                    try {
                        forcedWidth = Integer.parseInt(wm.group(1));
                    } catch (NumberFormatException ignored) {
                    }
                    path = spec.substring(0, wm.start()).trim();
                }
                if (path.startsWith("\"") && path.endsWith("\"") && path.length() >= 2) {
                    path = path.substring(1, path.length() - 1);
                }
                ResourceLocation texture = JournalImages.parseTextureId(path);
                int[] size = texture != null ? JournalImages.getSize(texture) : null;
                if (texture != null && size != null && size[0] > 0 && size[1] > 0) {
                    int drawW = forcedWidth != null ? forcedWidth : Math.min(size[0], maxWidth);
                    if (drawW > maxWidth) {
                        drawW = maxWidth;
                    }
                    if (drawW < 4) {
                        drawW = 4;
                    }
                    int drawH = Math.max(1, (int) Math.round((double) drawW * size[1] / size[0]));
                    int xOff = Math.max(0, (maxWidth - drawW) / 2);
                    int captionH = caption.isEmpty() ? 0 : font.lineHeight + 3;
                    out.add(new Element(TYPE_IMAGE, y, drawH + captionH, xOff, null, texture,
                            size[0], size[1], drawW, drawH, caption, 0));
                    y += drawH + captionH + 4;
                } else {
                    List<Span> alt = List.of(new Span(caption.isEmpty() ? "[изображение]" : "[изображение: " + caption + "]",
                            base.withItalic(true).withColor(TextColor.fromRgb(QUOTE))));
                    y = addWrapped(font, out, alt, maxWidth, 0, y);
                    y += 2;
                }
                i++;
                continue;
            }

            if (line.startsWith("### ")) {
                y = addHeading(font, out, line.substring(4), 3, base, maxWidth, y);
                i++;
                continue;
            }
            if (line.startsWith("## ")) {
                y = addHeading(font, out, line.substring(3), 2, base, maxWidth, y);
                i++;
                continue;
            }
            if (line.startsWith("# ")) {
                y = addHeading(font, out, line.substring(2), 1, base, maxWidth, y);
                i++;
                continue;
            }
            if (line.startsWith("- ") || line.startsWith("* ")) {
                String text = line.substring(2).trim();
                out.add(new Element(TYPE_TEXT, y, font.lineHeight + 1, 0,
                        Component.literal("•").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(BULLET))),
                        null, 0, 0, 0, 0, null, 0));
                y = addWrapped(font, out, parseInline(text, base), maxWidth, 10, y);
                y += 2;
                i++;
                continue;
            }
            if (line.startsWith("> ")) {
                String text = line.substring(2).trim();
                y = addWrapped(font, out, parseInline(text,
                        base.withItalic(true).withColor(TextColor.fromRgb(QUOTE))), maxWidth, 8, y);
                y += 3;
                i++;
                continue;
            }

            // paragraph: join consecutive plain lines
            StringBuilder paragraph = new StringBuilder(line);
            i++;
            while (i < lines.length) {
                String next = lines[i].trim();
                if (next.isEmpty() || isSpecialStart(next)) {
                    break;
                }
                paragraph.append(' ').append(next);
                i++;
            }
            y = addWrapped(font, out, parseInline(paragraph.toString(), base), maxWidth, 0, y);
            y += 3;
        }
        return new Layout(out, y);
    }

    public static void render(GuiGraphics graphics, Font font, Layout layout, int x, int topY, int width, int scrollY) {
        for (Element e : layout.elements) {
            int ey = topY + e.y() - scrollY;
            if (ey > topY + 4000) {
                break;
            }
            switch (e.type()) {
                case TYPE_TEXT -> graphics.drawString(font, e.text(), x + e.xOffset(), ey, INK, false);
                case TYPE_RULE -> graphics.fill(x + e.xOffset(), ey, x + width, ey + Math.max(1, e.height()), e.color());
                case TYPE_IMAGE -> {
                    if (e.image() != null) {
                        JournalImages.ensureLoaded(e.image());
                        graphics.blit(e.image(), x + e.xOffset(), ey, e.drawW(), e.drawH(),
                                0.0F, 0.0F, e.imgW(), e.imgH(), e.imgW(), e.imgH());
                    }
                    if (e.caption() != null && !e.caption().isEmpty()) {
                        Component caption = Component.literal(e.caption()).withStyle(Style.EMPTY
                                .withItalic(true).withColor(TextColor.fromRgb(QUOTE)));
                        int cw = font.width(caption);
                        graphics.drawString(font, caption, x + (width - cw) / 2, ey + e.drawH() + 2, QUOTE, false);
                    }
                }
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ block helpers

    private static Element rule(int y, int color) {
        return new Element(TYPE_RULE, y, 1, 0, null, null, 0, 0, 0, 0, null, color);
    }

    private static boolean isSpecialStart(String line) {
        return line.startsWith("# ") || line.startsWith("## ") || line.startsWith("### ")
                || line.startsWith("- ") || line.startsWith("* ") || line.startsWith("> ")
                || line.equals("---") || line.equals("***") || line.equals("___")
                || IMAGE_PATTERN.matcher(line).matches();
    }

    private static int addHeading(Font font, List<Element> out, String text, int level, Style base, int maxWidth, int y) {
        Style style;
        if (level == 1) {
            style = base.withBold(true).withColor(TextColor.fromRgb(HEADING_1));
        } else if (level == 2) {
            style = base.withBold(true).withColor(TextColor.fromRgb(HEADING_2));
        } else {
            style = base.withBold(true).withItalic(true).withColor(TextColor.fromRgb(HEADING_3));
        }
        y = addWrapped(font, out, parseInline(text, style), maxWidth, 0, y);
        if (level == 1) {
            out.add(rule(y + 1, HEADING_1));
            y += 4;
        }
        y += level == 1 ? 4 : 3;
        return y;
    }

    private static int addWrapped(Font font, List<Element> out, List<Span> spans, int maxWidth, int indent, int startY) {
        List<LinePart> lines = wrap(font, spans, maxWidth, indent);
        int y = startY;
        for (LinePart line : lines) {
            out.add(new Element(TYPE_TEXT, y, font.lineHeight + 1, line.indent(), line.component(),
                    null, 0, 0, 0, 0, null, 0));
            y += font.lineHeight + 1;
        }
        return y;
    }

    // ------------------------------------------------------------------ inline parsing

    private static List<Span> parseInline(String text, Style base) {
        List<Span> out = new ArrayList<>();
        parseRecursive(text, base, out);
        return out;
    }

    private static void parseRecursive(String s, Style style, List<Span> out) {
        StringBuilder buf = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            if (s.startsWith("**", i)) {
                int end = s.indexOf("**", i + 2);
                if (end > i + 1) {
                    flush(buf, style, out);
                    parseRecursive(s.substring(i + 2, end), style.withBold(true), out);
                    i = end + 2;
                    continue;
                }
            }
            if (s.startsWith("__", i)) {
                int end = s.indexOf("__", i + 2);
                if (end > i + 1) {
                    flush(buf, style, out);
                    parseRecursive(s.substring(i + 2, end), style.withUnderlined(true), out);
                    i = end + 2;
                    continue;
                }
            }
            if (s.startsWith("~~", i)) {
                int end = s.indexOf("~~", i + 2);
                if (end > i + 1) {
                    flush(buf, style, out);
                    parseRecursive(s.substring(i + 2, end), style.withStrikethrough(true), out);
                    i = end + 2;
                    continue;
                }
            }
            if (s.charAt(i) == '*') {
                int end = s.indexOf('*', i + 1);
                if (end > i + 1) {
                    flush(buf, style, out);
                    parseRecursive(s.substring(i + 1, end), style.withItalic(true), out);
                    i = end + 1;
                    continue;
                }
            }
            if (s.charAt(i) == '`') {
                int end = s.indexOf('`', i + 1);
                if (end > i + 1) {
                    flush(buf, style, out);
                    parseRecursive(s.substring(i + 1, end), style.withColor(TextColor.fromRgb(CODE)), out);
                    i = end + 1;
                    continue;
                }
            }
            if (s.startsWith("[color=", i)) {
                int close = s.indexOf(']', i + 7);
                int endTag = close > 0 ? s.indexOf("[/color]", close + 1) : -1;
                if (close > 0 && endTag > close) {
                    String hex = s.substring(i + 7, close).trim();
                    Style colored = style;
                    if (hex.startsWith("#")) {
                        hex = hex.substring(1);
                    }
                    try {
                        int rgb = Integer.parseInt(hex, 16) & 0xFFFFFF;
                        colored = style.withColor(TextColor.fromRgb(rgb));
                    } catch (NumberFormatException ignored) {
                    }
                    flush(buf, style, out);
                    parseRecursive(s.substring(close + 1, endTag), colored, out);
                    i = endTag + 8;
                    continue;
                }
            }
            buf.append(s.charAt(i));
            i++;
        }
        flush(buf, style, out);
    }

    private static void flush(StringBuilder buf, Style style, List<Span> out) {
        if (buf.length() > 0) {
            out.add(new Span(buf.toString(), style));
            buf.setLength(0);
        }
    }

    // ------------------------------------------------------------------ word wrapping

    private static List<Word> toWords(List<Span> spans) {
        List<Word> words = new ArrayList<>();
        List<Piece> pieces = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        Style currentStyle = null;
        for (Span span : spans) {
            if (span.text() == null || span.text().isEmpty()) {
                continue;
            }
            String t = span.text();
            for (int i = 0; i < t.length(); i++) {
                char c = t.charAt(i);
                if (Character.isWhitespace(c)) {
                    if (text.length() > 0) {
                        pieces.add(new Piece(text.toString(), currentStyle));
                        words.add(new Word(new ArrayList<>(pieces)));
                        pieces.clear();
                        text.setLength(0);
                        currentStyle = null;
                    }
                } else {
                    if (text.length() > 0 && !currentStyle.equals(span.style())) {
                        pieces.add(new Piece(text.toString(), currentStyle));
                        text.setLength(0);
                    }
                    if (text.length() == 0) {
                        currentStyle = span.style();
                    }
                    text.append(c);
                }
            }
        }
        if (text.length() > 0) {
            pieces.add(new Piece(text.toString(), currentStyle));
            words.add(new Word(pieces));
        }
        return words;
    }

    private static int wordWidth(Font font, Word word) {
        MutableComponent component = Component.empty();
        for (Piece piece : word.pieces()) {
            component.append(Component.literal(piece.text()).withStyle(piece.style()));
        }
        return font.width(component);
    }

    private static Component buildLine(Font font, List<Word> words) {
        MutableComponent line = Component.empty();
        Style spaceStyle = Style.EMPTY.withColor(TextColor.fromRgb(INK));
        for (int i = 0; i < words.size(); i++) {
            if (i > 0) {
                line.append(Component.literal(" ").withStyle(spaceStyle));
            }
            for (Piece piece : words.get(i).pieces()) {
                line.append(Component.literal(piece.text()).withStyle(piece.style()));
            }
        }
        return line;
    }

    private static List<Word> splitWord(Font font, Word word, int maxWidth) {
        List<Word> chunks = new ArrayList<>();
        List<Piece> current = new ArrayList<>();
        int currentWidth = 0;
        for (Piece piece : word.pieces()) {
            String text = piece.text();
            for (int i = 0; i < text.length(); i++) {
                String ch = String.valueOf(text.charAt(i));
                int cw = font.width(Component.literal(ch).withStyle(piece.style()));
                if (currentWidth + cw > maxWidth && !current.isEmpty()) {
                    chunks.add(new Word(new ArrayList<>(current)));
                    current.clear();
                    currentWidth = 0;
                }
                current.add(new Piece(ch, piece.style()));
                currentWidth += cw;
            }
        }
        if (!current.isEmpty()) {
            chunks.add(new Word(current));
        }
        return chunks;
    }

    private static List<LinePart> wrap(Font font, List<Span> spans, int maxWidth, int indent) {
        List<LinePart> lines = new ArrayList<>();
        List<Word> words = toWords(spans);
        if (words.isEmpty()) {
            return lines;
        }
        int avail = Math.max(12, maxWidth - indent);
        int spaceWidth = font.width(" ");
        List<Word> current = new ArrayList<>();
        int currentWidth = 0;

        for (Word word : words) {
            int ww = wordWidth(font, word);
            if (ww > avail) {
                if (!current.isEmpty()) {
                    lines.add(new LinePart(buildLine(font, current), indent));
                    current = new ArrayList<>();
                    currentWidth = 0;
                }
                List<Word> chunks = splitWord(font, word, avail);
                for (int k = 0; k < chunks.size(); k++) {
                    Word chunk = chunks.get(k);
                    if (k == chunks.size() - 1) {
                        current.add(chunk);
                        currentWidth = wordWidth(font, chunk);
                    } else {
                        lines.add(new LinePart(buildLine(font, List.of(chunk)), indent));
                    }
                }
                continue;
            }
            int needed = current.isEmpty() ? ww : currentWidth + spaceWidth + ww;
            if (needed <= avail) {
                current.add(word);
                currentWidth = needed;
            } else {
                lines.add(new LinePart(buildLine(font, current), indent));
                current = new ArrayList<>();
                current.add(word);
                currentWidth = ww;
            }
        }
        if (!current.isEmpty()) {
            lines.add(new LinePart(buildLine(font, current), indent));
        }
        return lines;
    }
}
