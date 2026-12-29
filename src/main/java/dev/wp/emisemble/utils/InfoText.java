package dev.wp.emisemble.utils;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Info-page text: EMI splits each component for wrapping and eats embedded breaks, so a line is a component. */
public final class InfoText {
    // Hosts ship breaks as real newlines and, where the lang value survived an extra escape, as a literal backslash-n.
    private static final Pattern BREAK = Pattern.compile("\\\\+n|\\r?\\n");

    private InfoText() {}

    /** One component per line, keeping the component untouched when it has no break to split on. */
    public static List<Component> lines(Component text) {
        String flat = text.getString();
        if (!BREAK.matcher(flat).find()) {
            return List.of(text);
        }
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(Component.empty());
        text.visit((style, part) -> {
            String[] pieces = BREAK.split(part, -1);
            for (int i = 0; i < pieces.length; i++) {
                if (i > 0) {
                    lines.add(Component.empty());
                }
                lines.getLast().append(Component.literal(pieces[i]).withStyle(style));
            }
            return Optional.empty();
        }, Style.EMPTY);
        while (lines.size() > 1 && lines.getLast().getString().isEmpty()) {
            lines.removeLast();
        }
        // A blank line has to carry a glyph, or the paragraph break collapses into the line above it.
        return lines.stream().<Component>map(line -> line.getString().isBlank() ? Component.literal(" ") : line).toList();
    }
}
