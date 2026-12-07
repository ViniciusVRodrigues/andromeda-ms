package andromeda.sei.ms.architecture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Leitura do codigo-fonte de {@code src/main/java} para os testes de arquitetura que olham imports
 * e chamadas (o que a reflexao nao enxerga). Caminhos relativos a {@code src/main/java}, com "/".
 */
final class SourceScan {

    static final Path MAIN = Path.of("src", "main", "java");

    record Source(String path, String text) {
        List<String> lines() {
            return text.lines().toList();
        }
    }

    private SourceScan() {}

    static List<Source> mainSources() {
        try (Stream<Path> files = Files.walk(MAIN)) {
            return files.filter(p -> p.toString().endsWith(".java"))
                    .sorted()
                    .map(SourceScan::read)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Source read(Path p) {
        try {
            String rel = MAIN.relativize(p).toString().replace('\\', '/');
            return new Source(rel, Files.readString(p));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Camada do arquivo pelo segmento do pacote: domain, application, infrastructure, presentation ou "". */
    static String layerOf(String path) {
        for (String layer : List.of("domain", "application", "infrastructure", "presentation")) {
            if (path.contains("/" + layer + "/")) return layer;
        }
        return "";
    }

    /** Nome simples da classe do arquivo. */
    static String simpleName(String path) {
        String file = path.substring(path.lastIndexOf('/') + 1);
        return file.substring(0, file.length() - ".java".length());
    }
}
