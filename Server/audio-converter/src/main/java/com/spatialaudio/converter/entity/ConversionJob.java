package com.spatialaudio.converter.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One upload -> convert -> download job. The client polls it by id. */
@Entity
@Table(name = "conversion_jobs")
public class ConversionJob {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(length = 255)
    private String originalFilename;

    @Enumerated(EnumType.STRING)
    @Column(length = 16, nullable = false)
    private EffectType effect;

    @Enumerated(EnumType.STRING)
    @Column(length = 16, nullable = false)
    private JobStatus status;

    @Column(nullable = false)
    private int progress;

    @Column(length = 255)
    private String message;

    @Column(length = 500)
    private String errorMessage;

    @Column(length = 512)
    private String inputPath;

    @Column(length = 512)
    private String outputPath;

    /** "wav" or "m4a" */
    @Column(length = 8)
    private String outputFormat;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ConversionJob() {
        // JPA
    }

    public ConversionJob(String id, String originalFilename, EffectType effect, String inputPath, String outputFormat) {
        this.id = id;
        this.originalFilename = originalFilename;
        this.effect = effect;
        this.inputPath = inputPath;
        this.outputFormat = outputFormat;
        this.status = JobStatus.PENDING;
        this.progress = 0;
        this.message = "Queued";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public String getId() { return id; }
    public String getOriginalFilename() { return originalFilename; }
    public EffectType getEffect() { return effect; }
    public JobStatus getStatus() { return status; }
    public int getProgress() { return progress; }
    public String getMessage() { return message; }
    public String getErrorMessage() { return errorMessage; }
    public String getInputPath() { return inputPath; }
    public String getOutputPath() { return outputPath; }
    public String getOutputFormat() { return outputFormat; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
