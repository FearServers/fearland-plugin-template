package br.fearland.example;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Generates a plugin from this template with the rename documented in the README (every {@code example} and
 * {@code Example}, in file contents and in paths), builds it with the project wrapper and inspects the jar.
 */
class GeneratedPluginTest {

    private static final String NAME = "zeta";
    private static final Set<String> NOT_COPIED = Set.of(".git", ".gradle", ".idea", "build", "graphify-out", "generatorTest");
    /** The wrapper and the README legitimately mention the old name; neither is plugin identity. */
    private static final Set<String> NOT_SCANNED = Set.of("gradlew", "gradlew.bat", "gradle", "README.md");

    @TempDir
    Path work;

    @Test
    void generatedPluginBuildsAndItsJarIsClean() throws Exception {
        Path plugin = generate("ok");

        Build build = gradle(plugin, "build");
        assertThat(build.exitCode).as(build.output).isZero();

        assertThat(leftovers(plugin)).as("template name left behind").isEmpty();

        Path jar = plugin.resolve("build/libs/fearland-" + NAME + "-1.0.0.jar");
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            List<String> entries = zip.stream().map(ZipEntry::getName).toList();
            assertThat(entries).noneMatch(n -> n.startsWith("br/fearland/core/") || n.startsWith("br/fearland/paper/")
                    || n.startsWith("br/fearland/runtime/") || n.startsWith("br/fearland/libs/"));

            Matcher main = Pattern.compile("(?m)^main: (\\S+)$").matcher(
                    new String(zip.getInputStream(zip.getEntry("plugin.yml")).readAllBytes(), StandardCharsets.UTF_8));
            assertThat(main.find()).isTrue();
            assertThat(entries).contains(main.group(1).replace('.', '/') + ".class");
            assertThat(main.group(1)).isEqualTo("br.fearland." + NAME + ".ZetaPlugin");
        }
    }

    @Test
    void bundlingTheApiFailsTheBuild() throws Exception {
        Path plugin = generate("embedded");
        Path script = plugin.resolve("build.gradle.kts");
        String text = Files.readString(script);
        String bundled = text.replace("compileOnly(\"br.fearland:core:", "implementation(\"br.fearland:core:");
        assertThat(bundled).isNotEqualTo(text);
        Files.writeString(script, bundled);

        Build build = gradle(plugin, "build");
        assertThat(build.exitCode).as(build.output).isNotZero();
        assertThat(build.output).contains("forbidden");
    }

    private Path generate(String dir) throws IOException {
        Path source = Path.of(System.getProperty("template.dir"));
        Path target = work.resolve(dir);
        copy(source, target);
        try (Stream<Path> files = Files.walk(target)) {
            for (Path file : files.filter(Files::isRegularFile).filter(GeneratedPluginTest::isText).toList()) {
                Files.writeString(file, rename(Files.readString(file)));
            }
        }
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(target)) {
            paths = walk.filter(p -> p.getFileName().toString().toLowerCase().contains("example"))
                    .sorted((a, b) -> b.getNameCount() - a.getNameCount()).toList();
        }
        for (Path path : paths) {
            Files.move(path, path.resolveSibling(rename(path.getFileName().toString())), StandardCopyOption.ATOMIC_MOVE);
        }
        return target;
    }

    private static String rename(String text) {
        return text.replace("example", NAME).replace("Example", "Zeta");
    }

    private static void copy(Path from, Path to) throws IOException {
        Files.createDirectories(to);
        try (Stream<Path> children = Files.list(from)) {
            for (Path child : children.toList()) {
                String name = child.getFileName().toString();
                if (NOT_COPIED.contains(name) || (from.endsWith("src") && name.equals("generatorTest"))) {
                    continue;
                }
                if (name.equals("README.md") && from.equals(Path.of(System.getProperty("template.dir")))) {
                    continue;
                }
                if (Files.isDirectory(child)) {
                    copy(child, to.resolve(name));
                } else {
                    Files.copy(child, to.resolve(name), StandardCopyOption.COPY_ATTRIBUTES);
                }
            }
        }
    }

    private static boolean isText(Path file) {
        String name = file.getFileName().toString();
        return !name.endsWith(".jar");
    }

    private static List<String> leftovers(Path plugin) throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(plugin)) {
            for (Path file : files.filter(f -> !f.equals(plugin)).toList()) {
                Path relative = plugin.relativize(file);
                String first = relative.getName(0).toString();
                if (NOT_SCANNED.contains(first) || first.equals("build") || first.equals(".gradle")) {
                    continue;
                }
                if (relative.toString().toLowerCase().contains("example")) {
                    found.add("path " + relative);
                } else if (Files.isRegularFile(file) && isText(file)
                        && Files.readString(file).toLowerCase().contains("example")) {
                    found.add("content " + relative);
                }
            }
        }
        return found;
    }

    private record Build(int exitCode, String output) {}

    private static Build gradle(Path dir, String task) throws Exception {
        String wrapper = System.getProperty("os.name").startsWith("Windows") ? "gradlew.bat" : "./gradlew";
        Process process = new ProcessBuilder(wrapper, "--no-daemon", "--console=plain", task)
                .directory(dir.toFile()).redirectErrorStream(true).start();
        byte[] output;
        try {
            output = process.getInputStream().readAllBytes();
            if (!process.waitFor(15, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("generated build timed out");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new Build(process.exitValue(), new String(output, StandardCharsets.UTF_8));
    }
}
