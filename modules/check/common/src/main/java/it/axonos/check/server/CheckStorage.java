package it.axonos.check.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import it.axonos.check.analysis.Finding;
import it.axonos.core.config.AxonConfigManager;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;


public final class CheckStorage {

    private CheckStorage() {
    }

    private static Path ignoredFile() {
        return AxonConfigManager.moduleDir("check").resolve("ignored.json");
    }

    public static Path reportFile() {
        return AxonConfigManager.moduleDir("check").resolve("report.txt");
    }

    public static Set<String> ignored() {
        Set<String> result = new TreeSet<>();
        AxonConfigManager.readJson(ignoredFile()).ifPresent(json -> {
            if (json.isJsonArray()) {
                for (JsonElement element : json.getAsJsonArray()) {
                    if (element.isJsonPrimitive()) {
                        result.add(element.getAsString());
                    }
                }
            }
        });
        return result;
    }

    public static void setIgnored(String key, boolean ignore) throws IOException {
        Set<String> keys = ignored();
        if (ignore ? keys.add(key) : keys.remove(key)) {
            JsonArray json = new JsonArray();
            keys.forEach(json::add);
            AxonConfigManager.writeJson(ignoredFile(), json);
        }
    }

    public static void writeReport(List<Finding> findings) throws IOException {
        StringBuilder text = new StringBuilder();
        for (Finding.Kind kind : Finding.Kind.values()) {
            List<Finding> ofKind = findings.stream().filter(finding -> finding.kind() == kind).toList();
            text.append(kind).append(" (").append(ofKind.size()).append(")\n");
            for (Finding finding : ofKind) {
                text.append("  ").append(finding.reason()).append("  ").append(finding.module().isEmpty() ? "" : finding.module() + ": ")
                    .append(finding.subject()).append("  ").append(String.join(", ", finding.details())).append('\n');
            }
        }
        AxonConfigManager.writeString(reportFile(), text.toString());
    }
}
