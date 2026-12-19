package com.akashic.remoticons.emote;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** The search box of the editor: case and accents are ignored ("nao" finds "Não"). */
public final class EmoteSearch {

    private EmoteSearch() {}

    public static String fold(String s) {
        if (s == null) return "";
        String d = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder b = new StringBuilder(d.length());
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (Character.getType(c) != Character.NON_SPACING_MARK) b.append(c);
        }
        return b.toString()
            .toLowerCase(Locale.ROOT)
            .trim();
    }

    /** The emotes whose shown name or id contains the query, in their original order. */
    public static List<Emote> filter(List<Emote> emotes, String query, Function<Emote, String> name) {
        String q = fold(query);
        List<Emote> out = new ArrayList<>();
        for (Emote e : emotes) {
            if (q.isEmpty() || fold(name.apply(e)).contains(q) || fold(e.id()).contains(q)) out.add(e);
        }
        return out;
    }
}
