package com.prototype.importservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface InputFileRepository extends JpaRepository<InputFile, UUID> {

    Optional<InputFile> findByFileNameAndDirectoryPath(String fileName, String directoryPath);

    boolean existsByFileNameAndDirectoryPathAndImportStatusIn(
            String fileName, String directoryPath, java.util.List<String> statuses);
}
