package com.prototype.handoffservice.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "input_files")
public class InputFileView {

    @Id
    private UUID id;

    @Column(name = "file_name", length = 255)
    private String fileName;

    public InputFileView() {}
    public UUID getId() { return id; }
    public String getFileName() { return fileName; }
}
