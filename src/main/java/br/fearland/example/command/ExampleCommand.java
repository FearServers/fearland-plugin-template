package br.fearland.example.command;

import br.fearland.core.text.CommonMessages;
import br.fearland.core.text.Messages;
import br.fearland.core.text.Placeholders;
import br.fearland.example.ExamplePlugin;
import br.fearland.example.config.ExampleConfigs;
import dev.jorel.commandapi.CommandAPICommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ExampleCommand {

    private ExampleCommand() {}

    /** Permission and player checks are made here so every reply comes from {@code messages.yml} or {@code CommonMessages}. */
    public static void register(@NotNull ExamplePlugin plugin, @NotNull ExampleConfigs configs, @NotNull CommonMessages common) {
        new CommandAPICommand("example")
                .executes((sender, args) -> {
                    if (!(sender instanceof Player player)) {
                        Messages.send(sender, common.playerOnly());
                        return;
                    }
                    if (!player.hasPermission(configs.settings().usePermission())) {
                        Messages.send(player, common.noPermission());
                        return;
                    }
                    Messages.send(player, configs.messages().hello(), Placeholders.of().text("player", player.getName()));
                })
                .register(plugin);
    }
}
