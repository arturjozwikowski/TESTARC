package com.prototype.importservice.service;

import com.prototype.importservice.config.FormatProfileConfig;
import com.prototype.importservice.domain.InputFile;
import com.prototype.importservice.domain.InputFileRepository;
import com.prototype.importservice.format.InputProfileType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class FileDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(FileDiscoveryService.class);

    private final FormatProfileConfig profileConfig;
    private final InputFileRepository inputFileRepository;

    public FileDiscoveryService(FormatProfileConfig profileConfig, InputFileRepository inputFileRepository) {
        this.profileConfig = profileConfig;
        this.inputFileRepository = inputFileRepository;
    }

    public List<InputFile> discoverAndRegisterFiles() {
        List<InputFile> discovered = new ArrayList<>();
        for (Map.Entry<String, FormatProfileConfig.ProfileEntry> entry : profileConfig.getFormatProfiles().entrySet()) {
            String profileKey = entry.getKey().toUpperCase();
            String basePath = entry.getValue().getBasePath();
            File dir = new File(basePath);
            if (!dir.exists() || !dir.isDirectory()) {
                log.warn("Profile directory not found or not a directory: {}", basePath);
                continue;
            }
            File[] csvFiles = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
            if (csvFiles == null) continue;

            for (File csvFile : csvFiles) {
                boolean alreadyKnown = inputFileRepository
                        .findByFileNameAndDirectoryPath(csvFile.getName(), basePath)
                        .isPresent();
                if (!alreadyKnown) {
                    InputFile inputFile = new InputFile();
                    inputFile.setFileName(csvFile.getName());
                    inputFile.setDirectoryPath(basePath);
                    inputFile.setFormatType(profileKey);
                    inputFile.setImportStatus("PENDING");
                    discovered.add(inputFileRepository.save(inputFile));
                    log.info("Discovered new file: {} [{}]", csvFile.getName(), profileKey);
                }
            }
        }
        return discovered;
    }

    public InputProfileType detectProfile(String directoryPath) {
        String normalized = Path.of(directoryPath).normalize().toString();
        for (Map.Entry<String, FormatProfileConfig.ProfileEntry> entry : profileConfig.getFormatProfiles().entrySet()) {
            String profileBasePath = Path.of(entry.getValue().getBasePath()).normalize().toString();
            if (normalized.startsWith(profileBasePath)) {
                try {
                    return InputProfileType.valueOf(entry.getKey().toUpperCase());
                } catch (IllegalArgumentException e) {
                    return InputProfileType.PROFILE_UNKNOWN;
                }
            }
        }
        return InputProfileType.PROFILE_UNKNOWN;
    }
}
