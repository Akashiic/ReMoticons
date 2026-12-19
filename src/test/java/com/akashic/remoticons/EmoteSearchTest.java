package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteSearch;

class EmoteSearchTest {

    private static String name(Emote e) {
        switch (e.id()) {
            case "no":
                return "Não";
            case "victory":
                return "Vitória";
            default:
                return "Dançar";
        }
    }

    @Test
    void ignoresCaseAndAccents() {
        List<Emote> all = Arrays.asList(new Emote("no"), new Emote("victory"), new Emote("dance"));
        assertEquals(Arrays.asList(new Emote("no")), EmoteSearch.filter(all, "NAO", EmoteSearchTest::name));
        assertEquals(Arrays.asList(new Emote("victory")), EmoteSearch.filter(all, "vito", EmoteSearchTest::name));
        assertEquals(Arrays.asList(new Emote("dance")), EmoteSearch.filter(all, "danc", EmoteSearchTest::name));
        assertEquals(
            3,
            EmoteSearch.filter(all, "  ", EmoteSearchTest::name)
                .size());
    }
}
