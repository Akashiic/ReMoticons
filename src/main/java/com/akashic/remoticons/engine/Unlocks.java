package com.akashic.remoticons.engine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Which emotes each player has unlocked, by UUID (a name changes, the UUID does not). A player may hold every emote
 * ({@code *}: also the ones added to the server later, for a streamer or a staff member) or a list of ids. Whether he
 * is an operator is not kept here: the server asks that each time ({@code ServerEngine}).
 *
 * <p>
 * Kept in a text file an admin can read and edit by hand, one player a line:
 *
 * <pre>
 * # comment
 * 069a79f4-44e9-4726-a5be-fca90e38aaf5 Notch: *
 * 61699b2e-d327-4a01-9f1e-0ea8c3f06bc6 jeb_: wave, sit, dance
 * </pre>
 *
 * The name is only there for whoever reads the file (it is the one the player had when last given something). No
 * Minecraft classes, so it is tested alone.
 */
public final class Unlocks {

    /** Every emote, the ones to come included. */
    public static final String ALL = "*";

    /** What one player holds. */
    public static final class Entry {

        String name;
        boolean all;
        final TreeSet<String> ids = new TreeSet<>();
        /** Words of the line the server could not read: written back as they were, for the admin to fix. */
        final List<String> unread = new ArrayList<>();

        Entry(String name) {
            this.name = name == null ? "" : name;
        }

        public String name() {
            return name;
        }

        public boolean all() {
            return all;
        }

        public Collection<String> ids() {
            return Collections.unmodifiableSet(ids);
        }

        boolean empty() {
            return !all && ids.isEmpty() && unread.isEmpty();
        }
    }

    private final Map<UUID, Entry> players = new LinkedHashMap<>();
    /** Lines of the file the server could not read (no UUID): written back as they were, never dropped. */
    private final List<String> unreadLines = new ArrayList<>();

    /** Whether the player holds this emote (not counting operators). */
    public boolean has(UUID player, String emote) {
        Entry e = players.get(player);
        return e != null && (e.all || e.ids.contains(emote));
    }

    /** Whether the player holds every emote. */
    public boolean hasAll(UUID player) {
        Entry e = players.get(player);
        return e != null && e.all;
    }

    /** The ids the player was given one by one (with {@link #hasAll} he holds the rest too). */
    public List<String> ids(UUID player) {
        Entry e = players.get(player);
        return e == null ? new ArrayList<>() : new ArrayList<>(e.ids);
    }

    /**
     * Gives emotes ({@link #ALL} gives every one). Returns how many the player did not have yet: 0 or 1 for
     * {@link #ALL}.
     */
    public int give(UUID player, String name, Collection<String> emotes) {
        Entry e = players.computeIfAbsent(player, k -> new Entry(name));
        if (name != null && !name.isEmpty()) e.name = name;
        int n = 0;
        for (String id : emotes) {
            if (ALL.equals(id)) {
                if (!e.all) n++;
                e.all = true;
            } else if (valid(id) && e.ids.add(id)) n++;
        }
        if (e.empty()) players.remove(player);
        return n;
    }

    /**
     * Takes emotes back ({@link #ALL} takes every one, the "everything" mark and the list). Taking one id from a player
     * who holds everything only takes that id from his list: he still holds it through the mark, which has to be
     * taken with {@link #ALL}. Returns how many were taken.
     */
    public int take(UUID player, Collection<String> emotes) {
        Entry e = players.get(player);
        if (e == null) return 0;
        int n = 0;
        for (String id : emotes) {
            if (ALL.equals(id)) {
                n += e.ids.size() + (e.all ? 1 : 0);
                e.all = false;
                e.ids.clear();
                e.unread.clear();
            } else if (e.ids.remove(id)) n++;
        }
        if (e.empty()) players.remove(player);
        return n;
    }

    /** The players in the file. */
    public Map<UUID, Entry> players() {
        return Collections.unmodifiableMap(players);
    }

    /** An emote id as the engine makes them ({@link EmoteDef}): no spaces, commas or the "all" mark. */
    public static boolean valid(String id) {
        if (id == null || id.isEmpty() || id.length() > 64 || ALL.equals(id)) return false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (Character.isWhitespace(c) || c == ',' || c == ':' || c == '#') return false;
        }
        return true;
    }

    // -- the file ------------------------------------------------------------------------------------------------

    /** Reads the file; lines it cannot read are listed in {@code warnings} and left out. */
    public static Unlocks read(Reader in, List<String> warnings) throws IOException {
        Unlocks u = new Unlocks();
        BufferedReader r = new BufferedReader(in);
        String line;
        int n = 0;
        while ((line = r.readLine()) != null) {
            n++;
            String s = (n == 1 && line.startsWith("\uFEFF") ? line.substring(1) : line).trim();
            if (s.isEmpty() || s.startsWith("#")) continue;
            int colon = s.indexOf(':');
            String head = colon < 0 ? s
                : s.substring(0, colon)
                    .trim();
            String tail = colon < 0 ? "" : s.substring(colon + 1);
            int space = head.indexOf(' ');
            String uuid = space < 0 ? head : head.substring(0, space);
            String name = space < 0 ? ""
                : head.substring(space + 1)
                    .trim();
            UUID id;
            try {
                id = UUID.fromString(uuid);
                // fromString takes short groups ("…-fca90e38aaf"), which would give the emotes to someone else
                if (!id.toString()
                    .equalsIgnoreCase(uuid)) throw new IllegalArgumentException(uuid);
            } catch (IllegalArgumentException e) {
                warnings.add("line " + n + ": not a UUID: " + uuid + " (kept as it is)");
                u.unreadLines.add(s);
                continue;
            }
            List<String> emotes = new ArrayList<>(), unread = new ArrayList<>();
            for (String part : tail.split(",")) {
                String e = part.trim();
                if (e.isEmpty()) continue;
                if (ALL.equals(e) || valid(e)) emotes.add(e);
                else {
                    warnings.add("line " + n + ": not an emote id: " + e + " (kept as it is)");
                    unread.add(e);
                }
            }
            u.give(id, name, emotes);
            if (!unread.isEmpty()) u.players.computeIfAbsent(id, k -> new Entry(name)).unread.addAll(unread);
        }
        return u;
    }

    public void write(Writer out) throws IOException {
        out.write("# ReMoticons: emotes desbloqueados por jogador (UUID, nome, e os emotes; * = todos, os futuros\n");
        out.write(
            "# também). Pode editar à mão (o servidor relê) ou usar /remoticons dar|tirar|ver. Operadores têm todos.\n");
        for (Map.Entry<UUID, Entry> p : players.entrySet()) {
            Entry e = p.getValue();
            List<String> list = new ArrayList<>();
            if (e.all) list.add(ALL);
            list.addAll(e.ids);
            list.addAll(e.unread);
            out.write(
                p.getKey() + (e.name.isEmpty() ? "" : " " + e.name.replace(':', '_'))
                    + ": "
                    + String.join(", ", list)
                    + "\n");
        }
        for (String line : unreadLines) out.write(line + "\n");
    }
}
