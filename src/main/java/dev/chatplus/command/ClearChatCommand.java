package dev.chatplus.command;

import dev.chatplus.config.ChatPlusConfig;
import dev.chatplus.util.Text;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ClearChatCommand implements CommandExecutor {
    private final ChatPlusConfig config;

    public ClearChatCommand(ChatPlusConfig config) {
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("chatplus.clearchat") && !sender.hasPermission("chatplus.admin")) {
            message(sender, "&#ED4245No permission.");
            return true;
        }

        int cleared = Bukkit.getOnlinePlayers().size();
        for (Player player : Bukkit.getOnlinePlayers()) {
            for (int line = 0; line < config.clearChatBlankLines(); line++) {
                player.sendMessage(" ");
            }
        }

        Map<String, String> placeholders = Map.of(
                "sender", senderName(sender),
                "count", Integer.toString(cleared)
        );
        String broadcast = Text.render(config.clearChatBroadcastMessage(), placeholders);
        if (!broadcast.isBlank()) {
            String rendered = Text.color(config.messagePrefix() + broadcast);
            Bukkit.getConsoleSender().sendMessage(rendered);
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendMessage(rendered);
            }
        }

        String senderMessage = Text.render(config.clearChatSenderMessage(), placeholders);
        if (!senderMessage.isBlank()) {
            message(sender, senderMessage);
        }
        return true;
    }

    private String senderName(CommandSender sender) {
        if (sender instanceof Player player) {
            return player.getName();
        }
        return "Console";
    }

    private void message(CommandSender sender, String message) {
        sender.sendMessage(Text.color(config.messagePrefix() + message));
    }
}
