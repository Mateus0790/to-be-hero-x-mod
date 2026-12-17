package dev.tobeherox.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A translatable chat message with an English fallback, rendered as a vanilla text component.
 * Mirrors {@code herox-core}'s {@code Msg}.
 */
public final class Msg {
    public final String key;
    public final String fallback;
    public final List<String> args = new ArrayList<>();
    public String color;

    public Msg(String key, String fallback) {
        this.key = key;
        this.fallback = fallback;
    }

    public Msg arg(Object value) {
        args.add(String.valueOf(value));
        return this;
    }

    public Msg color(String color) {
        this.color = color;
        return this;
    }

    /** The fallback with its arguments filled in. */
    public String plain() {
        StringBuilder out = new StringBuilder();
        int next = 0;
        String rest = fallback;
        int i;
        while ((i = rest.indexOf("%s")) >= 0) {
            out.append(rest, 0, i);
            out.append(next < args.size() ? args.get(next++) : "");
            rest = rest.substring(i + 2);
        }
        return out.append(rest).toString();
    }

    public String toJson() {
        StringBuilder s = new StringBuilder();
        s.append("{\"translate\":\"").append(jsonEscape(key)).append("\",\"fallback\":\"")
                .append(jsonEscape(fallback)).append('"');
        if (!args.isEmpty()) {
            s.append(",\"with\":[");
            for (int i = 0; i < args.size(); i++) {
                if (i > 0) s.append(',');
                s.append('"').append(jsonEscape(args.get(i))).append('"');
            }
            s.append(']');
        }
        if (color != null) s.append(",\"color\":\"").append(color).append('"');
        return s.append('}').toString();
    }

    public String tellraw(String target) {
        return "tellraw " + target + " " + toJson();
    }

    public String titleActionbar(String target) {
        return "title " + target + " actionbar " + toJson();
    }

    public static String jsonEscape(String s) {
        StringBuilder out = new StringBuilder(s.length());
        s.codePoints().forEach(c -> {
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", c));
                    else out.appendCodePoint(c);
            }
        });
        return out.toString();
    }
}
