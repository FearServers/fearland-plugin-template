package br.fearland.example.config;

import br.fearland.core.config.ConfigFile;
import br.fearland.core.config.Configs;
import br.fearland.libs.configurate.objectmapping.ConfigSerializable;
import br.fearland.libs.configurate.objectmapping.meta.Setting;
import java.nio.file.Path;
import org.jetbrains.annotations.NotNull;

/**
 * Loads {@code config.yml} and {@code messages.yml} together: a reload either publishes both or keeps the previous values.
 * The bundled files hold the defaults and the documentation. A plugin that already has installed files in another shape
 * migrates them with {@code ConfigMigration} before {@link #reload()}; a new plugin has nothing to migrate.
 */
public final class ExampleConfigs {

    private final ConfigFile<Settings> config;
    private final ConfigFile<Texts> messages;

    public ExampleConfigs(@NotNull Path dataDirectory, @NotNull ClassLoader owner) {
        this.config = new ConfigFile<>(dataDirectory.resolve("config.yml"), Settings.class).withBundledDefault(owner);
        this.messages = new ConfigFile<>(dataDirectory.resolve("messages.yml"), Texts.class)
                .withBundledDefault(owner)
                .withCategories();
    }

    /** @throws br.fearland.core.config.ConfigException if a file is invalid; the previous values stay published */
    public void reload() {
        Configs.load(config, messages);
    }

    public @NotNull Settings settings() {
        return config.get();
    }

    public @NotNull Texts messages() {
        return messages.get();
    }

    /** {@code config.yml}. A key the installed file lacks takes the default. */
    @ConfigSerializable
    public record Settings(@Setting("use-permission") String usePermission) {

        public Settings {
            usePermission = usePermission == null ? "fearland.example.use" : usePermission;
        }
    }

    /** {@code messages.yml}, in categories ({@code command}). One MiniMessage template per key; common texts come from {@code CommonMessages}. */
    @ConfigSerializable
    public record Texts(String hello) {

        public Texts {
            hello = hello == null ? "" : hello;
        }
    }
}
