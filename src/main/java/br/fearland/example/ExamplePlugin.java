package br.fearland.example;

import br.fearland.core.Services;
import br.fearland.core.text.CommonMessages;
import br.fearland.example.command.ExampleCommand;
import br.fearland.example.config.ExampleConfigs;
import org.bukkit.plugin.java.JavaPlugin;

public final class ExamplePlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        // Bootstrap order: configs -> Services.require -> migrate -> domain -> Services.register -> listeners -> commands.
        // A plugin with a database adds `Services.require(Database.class)`, its migrations, its services and
        // `Services.register(...)` between these two lines.
        ExampleConfigs configs = new ExampleConfigs(getDataPath(), getClass().getClassLoader());
        configs.reload();
        CommonMessages common = Services.require(CommonMessages.class);

        ExampleCommand.register(this, configs, common);
        getLogger().info("Example ready");
    }

    @Override
    public void onDisable() {
        // Cancel own tasks, close own executors and flush pending writes here; this template owns none.
    }
}
