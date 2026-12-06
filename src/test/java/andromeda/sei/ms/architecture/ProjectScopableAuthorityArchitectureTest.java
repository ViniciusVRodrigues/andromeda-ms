package andromeda.sei.ms.architecture;

import andromeda.sei.ms.shared.domain.security.PermissionCatalog;
import andromeda.sei.ms.shared.domain.security.PermissionScope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Um codigo PROJECT_SCOPABLE nunca e conferido com {@code hasAuthority}/{@code hasAnyAuthority}: as
 * authorities do token sao so as de organizacao, e o acesso por projeto passa pelo bean {@code @perm}
 * (AUDIT-TXT: regra que era so texto no CLAUDE.md). Excecoes de hoje na allowlist, com o motivo.
 */
class ProjectScopableAuthorityArchitectureTest {

    private static final Pattern AUTHORITY_CALL = Pattern.compile("has(?:Any)?Authority\\(([^)]*)\\)");
    private static final Pattern CODE = Pattern.compile("'([A-Z_]+)'");

    /** Controller#metodo -> motivo. */
    private static final Map<String, String> ALLOWLIST = Map.of(
            "WorkItemController#detail",
            "pre-filtro de organizacao combinado com @perm.canAccessWorkItem(#id), que faz a checagem por projeto");

    @Test
    void project_scopable_codes_are_never_checked_with_hasAuthority() {
        Set<String> scopable = scopableCodes();
        List<String> violations = new ArrayList<>();
        for (Class<?> controller : scanControllers()) {
            check(controller.getSimpleName(), controller, scopable, violations);
            for (Method m : controller.getDeclaredMethods()) {
                check(controller.getSimpleName() + "#" + m.getName(), m, scopable, violations);
            }
        }
        assertThat(violations)
                .as("codigo PROJECT_SCOPABLE em hasAuthority: use @perm.onProject/onSprint/onRepository/onBinding/"
                        + "onWorkItem/onAnyProject, ou ponha na allowlist deste teste com o motivo")
                .isEmpty();
    }

    @Test
    void the_check_catches_a_scopable_code_in_hasAuthority() {
        List<String> violations = new ArrayList<>();
        check("X#y", "hasAuthority('DASHBOARD_TEAM')", scopableCodes(), violations);
        check("X#z", "hasAuthority('USER_MANAGE') or @perm.onProject(#projectId, 'DASHBOARD_TEAM')", scopableCodes(), violations);
        assertThat(violations).containsExactly("X#y: DASHBOARD_TEAM");
    }

    private static void check(String key, AnnotatedElement element, Set<String> scopable, List<String> out) {
        PreAuthorize pre = element.getAnnotation(PreAuthorize.class);
        if (pre != null) check(key, pre.value(), scopable, out);
    }

    private static void check(String key, String expression, Set<String> scopable, List<String> out) {
        if (ALLOWLIST.containsKey(key)) return;
        Matcher call = AUTHORITY_CALL.matcher(expression);
        while (call.find()) {
            Matcher code = CODE.matcher(call.group(1));
            while (code.find()) {
                if (scopable.contains(code.group(1))) out.add(key + ": " + code.group(1));
            }
        }
    }

    private static Set<String> scopableCodes() {
        return PermissionCatalog.scopes().entrySet().stream()
                .filter(e -> e.getValue() == PermissionScope.PROJECT_SCOPABLE)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private static List<Class<?>> scanControllers() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        List<Class<?>> classes = new ArrayList<>();
        for (BeanDefinition bd : scanner.findCandidateComponents("andromeda.sei.ms")) {
            try {
                classes.add(Class.forName(bd.getBeanClassName()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return classes;
    }
}
