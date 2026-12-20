package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.engine.Unlocks;
import com.akashic.remoticons.engine.Wire;

class UnlocksTest {

    private static final UUID ANA = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
    private static final UUID BIA = UUID.fromString("61699b2e-d327-4a01-9f1e-0ea8c3f06bc6");

    @Test
    void nobodyHasAnythingAtFirst() {
        Unlocks u = new Unlocks();
        assertFalse(u.has(ANA, "wave"));
        assertFalse(u.hasAll(ANA));
    }

    @Test
    void givenEmotesAreHeldAndOnlyThose() {
        Unlocks u = new Unlocks();
        assertEquals(2, u.give(ANA, "Ana", Arrays.asList("wave", "sit")));
        assertEquals(0, u.give(ANA, "Ana", Collections.singletonList("wave")));
        assertTrue(u.has(ANA, "wave"));
        assertTrue(u.has(ANA, "sit"));
        assertFalse(u.has(ANA, "dance"));
        assertFalse(u.has(BIA, "wave"));
    }

    @Test
    void allCoversEmotesAddedLaterAndIsTakenWithStar() {
        Unlocks u = new Unlocks();
        u.give(ANA, "Ana", Arrays.asList("wave", Unlocks.ALL));
        assertTrue(u.has(ANA, "an_emote_added_tomorrow"));
        // taking one id does not take the "everything" mark
        assertEquals(1, u.take(ANA, Collections.singletonList("wave")));
        assertTrue(u.has(ANA, "wave"));
        assertEquals(1, u.take(ANA, Collections.singletonList(Unlocks.ALL)));
        assertFalse(u.has(ANA, "wave"));
        assertTrue(
            u.players()
                .isEmpty(),
            "a player left with nothing is dropped from the file");
    }

    @Test
    void theFileGoesAndComesBack() throws IOException {
        Unlocks u = new Unlocks();
        u.give(ANA, "Ana", Arrays.asList("wave", "sit"));
        u.give(BIA, "Bia", Collections.singletonList(Unlocks.ALL));
        StringWriter w = new StringWriter();
        u.write(w);
        List<String> warnings = new ArrayList<>();
        Unlocks back = Unlocks.read(new StringReader(w.toString()), warnings);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertTrue(back.has(ANA, "sit"));
        assertFalse(back.has(ANA, "dance"));
        assertTrue(back.hasAll(BIA));
        assertEquals(
            "Ana",
            back.players()
                .get(ANA)
                .name());
    }

    @Test
    void handWrittenLinesAreReadAndBadOnesReported() throws IOException {
        String file = "# comment\n" + "\n"
            + ANA
            + " Ana: wave,  sit ,\n"
            + "not-a-uuid Bia: wave\n"
            + BIA
            + ": *\n"
            + ANA
            + " Ana: bad id\n";
        List<String> warnings = new ArrayList<>();
        Unlocks u = Unlocks.read(new StringReader(file), warnings);
        assertTrue(u.has(ANA, "wave"));
        assertTrue(u.has(ANA, "sit"));
        assertTrue(u.hasAll(BIA));
        assertEquals(2, warnings.size(), warnings.toString());
    }

    @Test
    void ownedTravelsOnTheWire() throws IOException {
        Wire.Owned o = (Wire.Owned) Wire
            .decodeFromServer(Wire.encode(new Wire.Owned(false, Arrays.asList("wave", "sit"))));
        assertFalse(o.all);
        assertEquals(Arrays.asList("wave", "sit"), o.ids);
        Wire.Owned all = (Wire.Owned) Wire.decodeFromServer(Wire.encode(new Wire.Owned(true, new ArrayList<>())));
        assertTrue(all.all);
    }

    // -- audit 2026-12-20: hand edits must not be lost when a command saves the file -----------------------------

    @Test
    void aLineTheServerCannotReadIsKeptWhenTheFileIsWrittenAgain() throws IOException {
        List<String> warnings = new ArrayList<>();
        String typo = "069a79f4-44e9-4726-a5be-fca90e38aaf Ana: wave, sit";
        Unlocks u = Unlocks.read(new StringReader(typo + "\n" + BIA + " Bia: dance\n"), warnings);
        assertEquals(1, warnings.size());
        u.give(BIA, "Bia", Collections.singletonList("sit"));
        StringWriter out = new StringWriter();
        u.write(out);
        assertTrue(
            out.toString()
                .contains(typo),
            out.toString());
        assertTrue(u.has(BIA, "sit"));
    }

    @Test
    void anEmoteIdTheServerCannotReadKeepsItsLine() throws IOException {
        List<String> warnings = new ArrayList<>();
        String line = ANA + " Ana: wave, bad id";
        Unlocks u = Unlocks.read(new StringReader(line + "\n"), warnings);
        assertTrue(u.has(ANA, "wave"));
        StringWriter out = new StringWriter();
        u.write(out);
        assertTrue(
            out.toString()
                .contains("bad id"),
            out.toString());
    }

    @Test
    void aByteOrderMarkFromNotepadIsIgnored() throws IOException {
        List<String> warnings = new ArrayList<>();
        Unlocks u = Unlocks.read(new StringReader("\uFEFF" + ANA + " Ana: wave\n"), warnings);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertTrue(u.has(ANA, "wave"));
    }
}
