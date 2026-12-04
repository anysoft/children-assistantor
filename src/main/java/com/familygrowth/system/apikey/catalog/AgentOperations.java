package com.familygrowth.system.apikey.catalog;

import com.familygrowth.system.apikey.ApiKeyScope.ScopeView;
import org.springframework.core.io.ClassPathResource;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Only explicitly listed method/path pairs can be delegated. Each pair is an independent grant. */
public final class AgentOperations {
    public static final String PREFIX = "/api/v1/agent/business";
    private static final Map<String, Operation> OPERATIONS = load();

    private AgentOperations() {}

    public record Operation(String category, String method, String path, String label, String effect,
                            String childVariable, Set<String> authorities) {
        public String code() { return method + ":" + path; }
        public boolean accountOnly() { return childVariable.equals("-"); }
        public boolean available(Set<String> currentAuthorities) {
            return authorities.isEmpty() || !Collections.disjoint(authorities, currentAuthorities);
        }
        public ScopeView view() {
            return new ScopeView(code(), label, method + " " + PREFIX + path, category, effect, accountOnly(), method, PREFIX + path, null);
        }
    }

    public static Operation get(String code) { return OPERATIONS.get(code); }
    public static Collection<Operation> all() { return OPERATIONS.values(); }

    private static Map<String, Operation> load() {
        var operations = new LinkedHashMap<String, Operation>();
        try (var reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("agent-operations.tsv").getInputStream(), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] col = line.split("\t", -1);
                if (col.length != 7) throw new IllegalStateException("Invalid Agent operation: " + line);
                var entry = new Operation(col[0], col[1], col[2], col[3], col[4], col[5],
                        col[6].equals("-") ? Set.of() : Set.of(col[6].split("\\|")));
                if (operations.putIfAbsent(entry.code(), entry) != null)
                    throw new IllegalStateException("Duplicate Agent operation: " + entry.code());
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return Collections.unmodifiableMap(operations);
    }
}
