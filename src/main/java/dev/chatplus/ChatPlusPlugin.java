package dev.chatplus;

import dev.chatplus.api.ChatPlusApi;
import dev.chatplus.chat.ChatFilterService;
import dev.chatplus.chat.ChatRenderService;
import dev.chatplus.chat.ItemShareService;
import dev.chatplus.chat.LegacyChatListener;
import dev.chatplus.chat.NotificationService;
import dev.chatplus.command.ChatAdminCommand;
import dev.chatplus.command.ChatCommand;
import dev.chatplus.command.ClearChatCommand;
import dev.chatplus.config.ChatPlusConfig;
import dev.chatplus.config.ConfigReferenceWriter;
import dev.chatplus.settings.PlayerSettingsStore;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public final class ChatPlusPlugin extends JavaPlugin {
    private ChatPlusConfig chatConfig;
    private PlayerSettingsStore settingsStore;
    private NotificationService notificationService;

    @Override
    public void onEnable() {
        ConfigReferenceWriter.saveDefaultAndReferenceIfNeeded(this);

        chatConfig = new ChatPlusConfig(this);
        settingsStore = new PlayerSettingsStore(this, chatConfig);
        ChatFilterService filterService = new ChatFilterService(chatConfig, settingsStore);
        ItemShareService itemShareService = new ItemShareService(this, chatConfig);
        ChatRenderService renderService = new ChatRenderService(this, chatConfig);
        notificationService = new NotificationService(chatConfig, filterService);
        ChatPlusApi.register(notificationService, itemShareService);

        boolean modernChat = registerPaperChatListener(filterService, itemShareService, renderService);
        if (!modernChat) {
            getServer().getPluginManager().registerEvents(new LegacyChatListener(filterService, itemShareService, false), this);
        }
        getServer().getPluginManager().registerEvents(itemShareService, this);
        PluginCommand viewCommand = getCommand("chatplusview");
        if (viewCommand != null) {
            viewCommand.setExecutor(itemShareService);
        }

        ChatCommand chatCommand = new ChatCommand(chatConfig, settingsStore);
        PluginCommand chat = getCommand("chat");
        if (chat != null) {
            chat.setExecutor(chatCommand);
            chat.setTabCompleter(chatCommand);
        }

        ChatAdminCommand adminCommand = new ChatAdminCommand(chatConfig, settingsStore, notificationService, itemShareService);
        PluginCommand admin = getCommand("chatadmin");
        if (admin != null) {
            admin.setExecutor(adminCommand);
            admin.setTabCompleter(adminCommand);
        }

        ClearChatCommand clearChatCommand = new ClearChatCommand(chatConfig);
        PluginCommand clearChat = getCommand("clearchat");
        if (clearChat != null) {
            clearChat.setExecutor(clearChatCommand);
        }
    }

    private boolean registerPaperChatListener(ChatFilterService filterService, ItemShareService itemShareService,
                                             ChatRenderService renderService) {
        try {
            Class.forName("io.papermc.paper.event.player.AsyncChatEvent");
            Class<?> listenerClass = Class.forName("dev.chatplus.chat.PaperChatListener");
            Listener listener = (Listener) listenerClass
                    .getConstructor(ChatFilterService.class, ItemShareService.class, ChatRenderService.class)
                    .newInstance(filterService, itemShareService, renderService);
            getServer().getPluginManager().registerEvents(listener, this);
            getLogger().info("Using Paper modern chat event.");
            return true;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            getLogger().warning("Paper modern chat event was not available. Item shares will use plain legacy chat without hover tooltips.");
            return false;
        }
    }

    @Override
    public void onDisable() {
        ChatPlusApi.unregister();
        if (settingsStore != null) {
            settingsStore.save();
        }
    }
}
