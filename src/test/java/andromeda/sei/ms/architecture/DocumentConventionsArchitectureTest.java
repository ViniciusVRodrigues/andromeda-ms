package andromeda.sei.ms.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Convencoes de documento Mongo que antes eram so texto (AUDIT-TXT): colecao com nome explicito em
 * snake_case e os campos de todo documento ({@code id}, {@code organizationId}, {@code active},
 * {@code version} com {@code @Version}, {@code createdAt}, {@code updatedAt}). As excecoes de hoje
 * ficam nas allowlists, com o motivo.
 */
class DocumentConventionsArchitectureTest {

    private static final List<String> REQUIRED = List.of("id", "organizationId", "active", "version", "createdAt", "updatedAt");

    /** Documento -> campos obrigatorios que ele dispensa, com o motivo no comentario. */
    private static final Map<String, Set<String>> FIELD_ALLOWLIST = Map.of(
            // raiz do tenant: o proprio id e a organizacao
            "OrganizationDocument", Set.of("organizationId"),
            // catalogo global de permissoes
            "PermissionDocument", Set.of("organizationId"),
            // chaveados por e-mail, antes de haver organizacao; expiram por TTL
            "EmailVerificationDocument", Set.of("organizationId", "active", "version", "updatedAt"),
            "PasswordResetDocument", Set.of("organizationId", "active", "version", "updatedAt"),
            // log append-only de cada execucao do sync (tem startedAt/finishedAt); apagado so pelo Limpar dados.
            // Nao estava nas excecoes documentadas: achado da auditoria, registrado aqui como estado de hoje.
            "IntegrationSyncLogDocument", Set.of("active", "version", "createdAt", "updatedAt"));

    @Test
    void every_document_names_its_collection_in_snake_case() {
        List<String> violations = new ArrayList<>();
        for (Class<?> doc : scanDocuments()) {
            String collection = AnnotatedElementUtils.findMergedAnnotation(doc, Document.class).collection();
            if (!collection.matches("[a-z][a-z0-9]*(?:_[a-z0-9]+)*")) violations.add(doc.getSimpleName() + ": '" + collection + "'");
        }
        assertThat(violations).as("@Document(collection = \"snake_case_plural\") explicito").isEmpty();
    }

    @Test
    void every_document_has_the_standard_fields() {
        List<String> violations = new ArrayList<>();
        for (Class<?> doc : scanDocuments()) {
            violations.addAll(missingFields(doc, FIELD_ALLOWLIST.getOrDefault(doc.getSimpleName(), Set.of())));
        }
        assertThat(violations)
                .as("todo @Document tem id, organizationId, active, @Version version, createdAt e updatedAt; "
                        + "excecao vai para a allowlist deste teste com o motivo")
                .isEmpty();
    }

    @Test
    void a_document_without_the_standard_fields_is_reported() {
        assertThat(missingFields(BareDocument.class, Set.of()))
                .containsExactly("BareDocument: sem organizationId", "BareDocument: sem active",
                        "BareDocument: sem version", "BareDocument: sem createdAt", "BareDocument: sem updatedAt");
        assertThat(missingFields(VersionWithoutAnnotation.class, Set.of()))
                .containsExactly("VersionWithoutAnnotation: version sem @Version");
    }

    static List<String> missingFields(Class<?> doc, Set<String> exempt) {
        List<String> out = new ArrayList<>();
        for (String name : REQUIRED) {
            if (exempt.contains(name)) continue;
            Field f = field(doc, name);
            if (f == null) out.add(doc.getSimpleName() + ": sem " + name);
            else if (name.equals("version") && !f.isAnnotationPresent(Version.class)) {
                out.add(doc.getSimpleName() + ": version sem @Version");
            }
        }
        return out;
    }

    private static Field field(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) if (f.getName().equals(name)) return f;
        }
        return null;
    }

    static List<Class<?>> scanDocuments() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Document.class));
        List<Class<?>> classes = new ArrayList<>();
        for (BeanDefinition bd : scanner.findCandidateComponents("andromeda.sei.ms")) {
            if (bd.getBeanClassName().contains("Test")) continue;
            try {
                classes.add(Class.forName(bd.getBeanClassName()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return classes;
    }

    static class BareDocument {
        String id;
    }

    static class VersionWithoutAnnotation {
        String id;
        String organizationId;
        boolean active;
        Long version;
        java.time.Instant createdAt;
        java.time.Instant updatedAt;
    }
}
