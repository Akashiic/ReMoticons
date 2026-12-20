package com.akashic.remoticons.server;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;

import com.akashic.remoticons.engine.EmoteLibrary;
import com.akashic.remoticons.engine.Unlocks;
import com.mojang.authlib.GameProfile;

/**
 * {@code /remoticons} (alias {@code /emotes}), for operators and the console:
 * <ul>
 * <li>{@code reload}: reads the emotes folder again; {@code list}: what it holds;</li>
 * <li>{@code dar <jogador> <emote...|*>}: unlocks emotes for a player ({@code *}: every one, the ones to come too);
 * {@code liberartudo <jogador>} is {@code dar <jogador> *};</li>
 * <li>{@code tirar <jogador> <emote...|*>}: takes them back;</li>
 * <li>{@code ver <jogador>}: what he has.</li>
 * </ul>
 * English names work too ({@code give}, {@code unlockall}, {@code take}, {@code show}). A store or another plugin
 * unlocks an emote by running {@code remoticons dar <player> <emote>} from the console; the player may be named by
 * UUID too (always found, also before he ever joined).
 */
public final class EmoteCommand extends CommandBase {

    private static final String[] SUBS = { "dar", "tirar", "liberartudo", "ver", "list", "reload" };

    @Override
    public String getCommandName() {
        return "remoticons";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/remoticons <dar|tirar|liberartudo|ver|list|reload> [jogador] [emote...|*]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        ServerEngine engine = ServerEngine.current();
        if (engine == null) return;
        String sub = args.length == 0 ? "list" : args[0].toLowerCase();
        switch (sub) {
            case "reload":
                reload(sender, engine);
                return;
            case "dar":
            case "give":
                change(sender, engine, args, true);
                return;
            case "liberartudo":
            case "unlockall":
                if (args.length < 2) usage(sender);
                else change(sender, engine, new String[] { "dar", args[1], Unlocks.ALL }, true);
                return;
            case "tirar":
            case "take":
                change(sender, engine, args, false);
                return;
            case "ver":
            case "show":
                show(sender, engine, args);
                return;
            case "list":
                list(sender, engine);
                return;
            default:
                usage(sender);
        }
    }

    private static void usage(ICommandSender sender) {
        say(sender, "§e/remoticons dar <jogador> <emote...|*>  §7desbloqueia (* = todos, os futuros também)");
        say(sender, "§e/remoticons tirar <jogador> <emote...|*>  §7bloqueia de novo");
        say(sender, "§e/remoticons liberartudo <jogador>  §7o mesmo que dar <jogador> *");
        say(sender, "§e/remoticons ver <jogador>  §7o que ele tem");
        say(sender, "§e/remoticons list | reload");
    }

    private static void change(ICommandSender sender, ServerEngine engine, String[] args, boolean give) {
        if (args.length < 3) {
            usage(sender);
            return;
        }
        GameProfile who = engine.profile(args[1]);
        if (who == null || who.getId() == null) {
            say(
                sender,
                "§cJogador desconhecido: " + args[1]
                    + " §7(ele precisa ter entrado neste servidor uma vez; ou use o UUID dele, que nunca falha)");
            return;
        }
        if (!engine.unlocksWritable()) {
            say(
                sender,
                "§cO arquivo " + engine.unlocksFile()
                    .getPath() + " não pôde ser lido; nada foi mudado (veja o log).");
            return;
        }
        List<String> emotes = new ArrayList<>();
        List<String> unknown = new ArrayList<>();
        for (int i = 2; i < args.length; i++) {
            for (String part : args[i].split(",")) {
                String id = part.trim();
                if (id.isEmpty()) continue;
                if (Unlocks.ALL.equals(id) || engine.library()
                    .get(id) != null || !give && Unlocks.valid(id)) emotes.add(id);
                else unknown.add(id);
            }
        }
        if (!unknown.isEmpty()) {
            say(sender, "§cEmote desconhecido: " + String.join(", ", unknown) + " §7(veja /remoticons list)");
            if (emotes.isEmpty()) return;
        }
        Unlocks u = engine.unlocks();
        // a player named by UUID who never joined has no name yet: the file gets it when he is given something later
        String name = who.getName()
            .equals(
                who.getId()
                    .toString()) ? "" : who.getName();
        int n = give ? u.give(who.getId(), name, emotes) : u.take(who.getId(), emotes);
        if (!engine.saveUnlocks()) say(
            sender,
            "§cNão consegui gravar " + engine.unlocksFile()
                .getPath() + " (veja o log).");
        engine.refresh(who.getId());
        boolean all = emotes.contains(Unlocks.ALL);
        if (give) say(
            sender,
            all ? "§a" + who.getName() + " agora tem todos os emotes (os futuros também)."
                : "§a" + n + " emote(s) desbloqueado(s) para " + who.getName() + ".");
        else say(
            sender,
            "§a" + n
                + " desbloqueio(s) tirado(s) de "
                + who.getName()
                + (u.hasAll(who.getId()) ? ". §eEle ainda tem todos (*): use tirar " + who.getName() + " *" : "."));
    }

    private static void show(ICommandSender sender, ServerEngine engine, String[] args) {
        if (args.length < 2) {
            usage(sender);
            return;
        }
        GameProfile who = engine.profile(args[1]);
        if (who == null || who.getId() == null) {
            say(sender, "§cJogador desconhecido: " + args[1] + " §7(use o nome com que ele entrou, ou o UUID)");
            return;
        }
        Unlocks u = engine.unlocks();
        if (engine.isOp(who)) say(sender, "§a" + who.getName() + " é operador: usa todos os emotes.");
        if (u.hasAll(who.getId())) say(sender, "§a" + who.getName() + " tem todos os emotes (*).");
        List<String> ids = u.ids(who.getId());
        say(
            sender,
            "§a" + who.getName()
                + ": "
                + (ids.isEmpty() ? "§7nenhum emote dado um a um" : String.join(", ", ids))
                + " §8("
                + engine.unlocksFile()
                    .getPath()
                + ")");
        if (!ServerConfig.locked) say(sender, "§eOs emotes estão liberados para todos (locked=false na config).");
    }

    private static void reload(ICommandSender sender, ServerEngine engine) {
        EmoteLibrary l = engine.reload();
        say(
            sender,
            "§a" + l.emotes()
                .size()
                + " emotes lidos de "
                + engine.folder()
                    .getPath()
                + (l.warnings()
                    .isEmpty() ? ""
                        : " §e(" + l.warnings()
                            .size() + " avisos, veja o log do servidor)"));
        int shown = 0;
        for (String w : l.warnings()) {
            if (shown++ >= 8) break;
            say(sender, "§e- " + w);
        }
    }

    private static void list(ICommandSender sender, ServerEngine engine) {
        List<String> lines = engine.describe();
        say(
            sender,
            "§a" + lines.size()
                + " emotes em "
                + engine.folder()
                    .getPath());
        for (String line : lines) say(sender, "§7- " + line);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, SUBS);
        String sub = args[0].toLowerCase();
        boolean names = Arrays.asList("dar", "give", "tirar", "take", "liberartudo", "unlockall", "ver", "show")
            .contains(sub);
        if (args.length == 2 && names) return getListOfStringsMatchingLastWord(
            args,
            MinecraftServer.getServer()
                .getAllUsernames());
        ServerEngine engine = ServerEngine.current();
        if (args.length >= 3 && engine != null
            && Arrays.asList("dar", "give", "tirar", "take")
                .contains(sub)) {
            List<String> ids = new ArrayList<>();
            ids.add(Unlocks.ALL);
            for (Map.Entry<String, EmoteLibrary.Loaded> e : engine.library()
                .emotes()
                .entrySet()) ids.add(e.getKey());
            return getListOfStringsMatchingLastWord(args, ids.toArray(new String[0]));
        }
        return null;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }

    private static void say(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("emotes");
    }
}
