package andromeda.sei.ms.architecture;

import andromeda.sei.ms.architecture.SourceScan.Source;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regras de codigo que antes so existiam em texto (CLAUDE.md e .claude/instructions), agora
 * conferidas no build (AUDIT-TXT). Cada allowlist guarda as excecoes de hoje com o motivo: para
 * aceitar um caso novo, ponha-o na allowlist com o motivo, ou corrija o codigo.
 */
class CodingConventionsArchitectureTest {

    private static final Pattern IMPORT = Pattern.compile("(?m)^import\\s+(?:static\\s+)?([\\w.]+)");

    // ---------- camadas ----------

    /** Arquivos de domain com import de Spring hoje. */
    private static final Map<String, String> DOMAIN_SPRING_ALLOWLIST = Map.of(
            "AiUsageAllocationRepository",
            "porta paginada usa Page/Pageable do Spring Data; trocar por tipo proprio e outro cartao");

    @Test
    void domain_has_no_spring_lombok_or_outer_layer_imports() {
        List<String> violations = new ArrayList<>();
        for (Source s : SourceScan.mainSources()) {
            if (!SourceScan.layerOf(s.path()).equals("domain")) continue;
            for (String imp : imports(s)) {
                boolean outerLayer = imp.matches("andromeda\\.sei\\.ms\\..*\\.(application|infrastructure|presentation)\\..*");
                boolean framework = imp.startsWith("org.springframework.") || imp.startsWith("lombok.");
                if (outerLayer || (framework && !DOMAIN_SPRING_ALLOWLIST.containsKey(SourceScan.simpleName(s.path())))) {
                    violations.add(s.path() + " -> " + imp);
                }
            }
        }
        assertThat(violations)
                .as("domain e Java puro: sem Spring, sem Lombok e sem import de application, infrastructure ou presentation")
                .isEmpty();
    }

    @Test
    void application_and_infrastructure_do_not_import_presentation() {
        List<String> violations = new ArrayList<>();
        for (Source s : SourceScan.mainSources()) {
            String layer = SourceScan.layerOf(s.path());
            if (!layer.equals("application") && !layer.equals("infrastructure")) continue;
            for (String imp : imports(s)) {
                if (imp.matches("andromeda\\.sei\\.ms\\..*\\.presentation\\..*")) violations.add(s.path() + " -> " + imp);
            }
        }
        assertThat(violations).as("presentation depende de application; nunca o contrario").isEmpty();
    }

    // ---------- injecao ----------

    private static final Pattern FIELD_INJECTION = Pattern.compile(
            "@Autowired\\s+(?:@\\w+(?:\\([^)]*\\))?\\s+)*(?:private|protected|public)?\\s*(?:final\\s+)?[\\w.<>,?\\[\\] ]+\\s+\\w+\\s*;");

    @Test
    void no_field_injection() {
        List<String> violations = SourceScan.mainSources().stream()
                .filter(s -> FIELD_INJECTION.matcher(s.text()).find())
                .map(Source::path)
                .toList();
        assertThat(violations).as("@Autowired so em construtor; prefira @RequiredArgsConstructor").isEmpty();
    }

    // ---------- soft delete ----------

    private static final Pattern HARD_DELETE = Pattern.compile(
            "\\b(?:mongoTemplate|mongoOperations|template)\\s*\\.\\s*(?:remove|findAndRemove|findAllAndRemove)\\s*\\("
                    + "|\\.\\s*(?:deleteById|deleteAll|deleteAllById|deleteAllInBatch)\\s*\\("
                    + "|\\bdeleteBy\\w*\\s*\\(");

    /**
     * Arquivos que apagam de verdade hoje, alem dos {@code *Wiper} (Limpar dados da integracao) e
     * {@code *Purger} (excluir organizacao), que sao as duas excecoes decididas pela pessoa.
     */
    private static final Map<String, String> HARD_DELETE_ALLOWLIST = Map.of(
            "AiUsageAllocationRepository", "realocacao troca as linhas da alocacao do mesmo uso (alocacao e derivada)",
            "AiUsageAllocationRepositoryImpl", "idem",
            "AiUsageAllocationMongoRepository", "idem",
            "AutoAssignAllocationUseCase", "idem",
            "ManualAllocateUseCase", "idem",
            "SaveAllocationUseCase", "idem",
            "AgentUploadBatchRepositoryImpl", "lote de upload reclamado e fila, nao dado da organizacao",
            "IntegrationSyncLogRepository", "chamado so pelo Limpar dados (WipeIntegrationDataUseCase)",
            "IntegrationSyncLogRepositoryImpl", "idem",
            "WipeIntegrationDataUseCase", "o proprio Limpar dados");

    @Test
    void hard_delete_only_in_wipers_purgers_and_allowlist() {
        List<String> violations = new ArrayList<>();
        for (Source s : SourceScan.mainSources()) {
            String name = SourceScan.simpleName(s.path());
            if (name.contains("Wiper") || name.contains("Purger") || HARD_DELETE_ALLOWLIST.containsKey(name)) continue;
            if (HARD_DELETE.matcher(s.text()).find()) violations.add(s.path());
        }
        assertThat(violations)
                .as("soft delete (active = false); hard delete so no Limpar dados (*Wiper) e na exclusao da "
                        + "organizacao (*Purger), ou na allowlist deste teste com o motivo")
                .isEmpty();
    }

    // ---------- excecoes ----------

    private static final Pattern EXTENDS = Pattern.compile("class\\s+(\\w+Exception)\\s+extends\\s+(\\w+)");
    private static final Pattern LITERAL_CODE = Pattern.compile("super\\(\\s*\"([^\"]*)\"");
    private static final Pattern CODE_FORMAT = Pattern.compile("[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+");

    /** Excecoes de domain que nao estendem DomainException de proposito. */
    private static final Map<String, String> EXCEPTION_ALLOWLIST = Map.of(
            "VcsBranchNotFoundException", "sinal interno do sync, nunca chega a uma resposta HTTP");

    @Test
    void domain_exceptions_extend_the_domain_hierarchy() {
        List<String> violations = new ArrayList<>();
        for (Source s : SourceScan.mainSources()) {
            if (!s.path().contains("/domain/exception/")) continue;
            Matcher m = EXTENDS.matcher(s.text());
            while (m.find()) {
                String parent = m.group(2);
                boolean jdkParent = parent.equals("RuntimeException") || parent.equals("Exception");
                if (jdkParent && !m.group(1).equals("DomainException") && !EXCEPTION_ALLOWLIST.containsKey(m.group(1))) {
                    violations.add(s.path() + " extends " + parent);
                }
            }
        }
        assertThat(violations).as("excecao de domain estende DomainException ou um subtipo dela").isEmpty();
    }

    @Test
    void literal_error_codes_are_upper_snake_case() {
        List<String> violations = new ArrayList<>();
        for (Source s : SourceScan.mainSources()) {
            if (!s.path().endsWith("Exception.java") || EXCEPTION_ALLOWLIST.containsKey(SourceScan.simpleName(s.path()))) continue;
            Matcher m = LITERAL_CODE.matcher(s.text());
            while (m.find()) {
                if (!CODE_FORMAT.matcher(m.group(1)).matches()) violations.add(s.path() + ": " + m.group(1));
            }
        }
        assertThat(violations).as("codigo de erro no formato ENTIDADE_MOTIVO (ex.: USER_NOT_FOUND)").isEmpty();
    }

    // ---------- provas de que os padroes pegam o caso ruim ----------

    @Test
    void the_patterns_catch_the_bad_cases() {
        assertThat(FIELD_INJECTION.matcher("@Autowired\n    private UserRepository repo;").find()).isTrue();
        assertThat(FIELD_INJECTION.matcher("@Autowired\n    public Foo(UserRepository repo) {").find()).isFalse();
        assertThat(HARD_DELETE.matcher("mongoTemplate.remove(query, X.class)").find()).isTrue();
        assertThat(HARD_DELETE.matcher("repository.deleteById(id)").find()).isTrue();
        assertThat(HARD_DELETE.matcher("map.remove(key)").find()).isFalse();
        assertThat(CODE_FORMAT.matcher("USER_NOT_FOUND").matches()).isTrue();
        assertThat(CODE_FORMAT.matcher("userNotFound").matches()).isFalse();
        assertThat(SourceScan.layerOf("andromeda/sei/ms/feature/x/domain/Foo.java")).isEqualTo("domain");
    }

    private static List<String> imports(Source s) {
        List<String> out = new ArrayList<>();
        Matcher m = IMPORT.matcher(s.text());
        while (m.find()) out.add(m.group(1));
        return out;
    }
}
