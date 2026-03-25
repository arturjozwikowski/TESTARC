package com.prototype.handoffservice.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "output_files")
public class OutputFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "file_name", nullable = false, length = 200)
    private String fileName;

    @Column(name = "file_path", nullable = false, unique = true, length = 500)
    private String filePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_result", nullable = false, length = 20)
    private GenerationResult generationResult;

    @Column(name = "generation_message", length = 500)
    private String generationMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public OutputFile() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPaymentId() { return paymentId; }
    public void setPaymentId(UUID paymentId) { this.paymentId = paymentId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public GenerationResult getGenerationResult() { return generationResult; }
    public void setGenerationResult(GenerationResult generationResult) { this.generationResult = generationResult; }
    public String getGenerationMessage() { return generationMessage; }
    public void setGenerationMessage(String generationMessage) { this.generationMessage = generationMessage; }
    public Instant getCreatedAt() { return createdAt; }
}
