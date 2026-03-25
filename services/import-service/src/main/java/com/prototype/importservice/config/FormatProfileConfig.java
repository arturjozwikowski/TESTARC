package com.prototype.importservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "import")
public class FormatProfileConfig {

    private final Map<String, ProfileEntry> formatProfiles = new LinkedHashMap<>();
    private String outputBasePath = "/data/output";

    public Map<String, ProfileEntry> getFormatProfiles() {
        return formatProfiles;
    }

    public String getOutputBasePath() {
        return outputBasePath;
    }

    public void setOutputBasePath(String outputBasePath) {
        this.outputBasePath = outputBasePath;
    }

    public static class ProfileEntry {
        private String basePath;

        public String getBasePath() {
            return basePath;
        }

        public void setBasePath(String basePath) {
            this.basePath = basePath;
        }
    }
}
