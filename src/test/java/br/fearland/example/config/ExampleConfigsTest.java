package br.fearland.example.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExampleConfigsTest {

    @TempDir
    Path data;

    @Test
    void bundledFilesLoadAndKeepTheirCategorizedMessages() {
        ExampleConfigs configs = new ExampleConfigs(data, getClass().getClassLoader());

        configs.reload();

        assertThat(configs.settings().usePermission()).isEqualTo("fearland.example.use");
        assertThat(configs.messages().hello()).contains("{player}");
    }
}
