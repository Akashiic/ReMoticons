package com.akashic.remoticons.server;

import java.util.Arrays;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;

import com.akashic.remoticons.engine.EmoteLibrary;

/** {@code /remoticons reload} reads the emotes folder again; {@code /remoticons list} shows what it holds. */
public final class EmoteCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "remoticons";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/remoticons <reload|list>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        ServerEngine engine = ServerEngine.current();
        if (engine == null) return;
        String sub = args.length == 0 ? "list" : args[0];
        if ("reload".equalsIgnoreCase(sub)) {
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
            return;
        }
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
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "reload", "list") : null;
    }

    private static void say(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("emotes");
    }
}
