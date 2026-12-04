package ir.ac.store.architecture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Checks source dependencies, including fully qualified references, without extra libraries. */
class ModuleArchitectureTest {
    private static final String ROOT = "ir.ac.store.";
    private static final Pattern PACKAGE = Pattern.compile("package\\s+([\\w.]+);");
    private static final Pattern REFERENCE = Pattern.compile("ir\\.ac\\.store\\.[\\w.]+(?:\\*)?");

    @Test void domainDependsOnlyOnItsOwnDomainAndSharedKernel() throws IOException {
        check((owner, dependency) -> !owner.contains(".domain.")
                || dependency.startsWith(owner.substring(0, owner.indexOf(".domain.")) + ".domain.")
                || dependency.startsWith(ROOT + "shared.kernel."));
    }

    @Test void moduleInternalsArePrivateAndApplicationNeverDependsOnInfrastructure() throws IOException {
        check((owner, dependency) -> {
            if (owner.contains(".application.") && dependency.contains(".infrastructure.")) { return false; }
            if (!owner.startsWith(ROOT + "modules.")) { return true; }
            String module = owner.substring(0, owner.indexOf('.', (ROOT + "modules.").length()));
            if (dependency.startsWith(module + ".")) { return true; }
            if (dependency.startsWith(ROOT + "shared.kernel.")) { return true; }
            if (owner.contains(".infrastructure.") && dependency.startsWith(ROOT + "shared.infrastructure.")) { return true; }
            return dependency.startsWith(ROOT + "modules.") && dependency.contains(".api.");
        });
    }

    @Test void publicContractsExposeOnlyPublicContractsAndSharedValues() throws IOException {
        check((owner, dependency) -> !owner.contains(".api.")
                || dependency.contains(".api.") || dependency.startsWith(ROOT + "shared.kernel."));
    }

    @Test void sharedKernelHasNoDependencyOnModulesOrOuterLayers() throws IOException {
        check((owner, dependency) -> !owner.startsWith(ROOT + "shared.kernel.")
                || dependency.startsWith(ROOT + "shared.kernel."));
    }

    @Test void workflowsAndPresentationUseOnlyModuleApis() throws IOException {
        check((owner, dependency) -> !(owner.startsWith(ROOT + "workflows.")
                || owner.startsWith(ROOT + "presentation."))
                || !dependency.startsWith(ROOT + "modules.") || dependency.contains(".api."));
    }

    @Test void moduleDependenciesHaveNoCycles() throws IOException {
        Map<String, Set<String>> edges = new HashMap<>();
        try (var files = Files.walk(Path.of("src/main/java/ir/ac/store/modules"))) {
            for (Path path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(path);
                var declaration = PACKAGE.matcher(source);
                assertTrue(declaration.find());
                String owner = declaration.group(1).split("\\.")[4];
                edges.computeIfAbsent(owner, key -> new HashSet<>());
                var references = REFERENCE.matcher(source.substring(declaration.end()));
                while (references.find()) {
                    String dependency = references.group();
                    if (dependency.startsWith(ROOT + "modules.")) {
                        String other = dependency.split("\\.")[4];
                        if (!owner.equals(other)) { edges.get(owner).add(other); }
                    }
                }
            }
        }
        for (String module : edges.keySet()) { visit(module, edges, new HashSet<>(), new HashSet<>()); }
    }

    private void visit(String module, Map<String, Set<String>> edges, Set<String> visiting, Set<String> visited) {
        if (visited.contains(module)) { return; }
        assertTrue(visiting.add(module), "Module dependency cycle through " + module);
        for (String dependency : edges.getOrDefault(module, Set.of())) { visit(dependency, edges, visiting, visited); }
        visiting.remove(module);
        visited.add(module);
    }

    @Test void repositoriesAreDomainInterfacesAndAdaptersLiveInInfrastructure() throws IOException {
        List<String> errors = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java/ir/ac/store"))) {
            for (Path path : files.filter(p -> p.toString().endsWith("Repository.java")).toList()) {
                String source = Files.readString(path);
                if (path.getFileName().toString().startsWith("InMemory")) {
                    if (!source.contains(".infrastructure.persistence.memory;")) { errors.add(path.toString()); }
                } else if (!source.contains(".domain.repository;") || !source.contains("public interface ")) {
                    errors.add(path.toString());
                }
            }
        }
        assertEquals(List.of(), errors);
    }

    private void check(DependencyRule rule) throws IOException {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java/ir/ac/store"))) {
            for (Path path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(path);
                var declaration = PACKAGE.matcher(source);
                assertTrue(declaration.find(), path.toString());
                String owner = declaration.group(1) + "." + path.getFileName().toString().replace(".java", "");
                var references = REFERENCE.matcher(source.substring(declaration.end()));
                while (references.find()) {
                    String dependency = references.group();
                    if (!rule.allows(owner, dependency)) { violations.add(owner + " -> " + dependency); }
                }
            }
        }
        assertEquals(List.of(), violations);
    }

    @FunctionalInterface
    private interface DependencyRule { boolean allows(String owner, String dependency); }
}
