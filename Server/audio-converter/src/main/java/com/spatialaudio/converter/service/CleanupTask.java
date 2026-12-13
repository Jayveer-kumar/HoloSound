package com.spatialaudio.converter.service;

import com.spatialaudio.converter.entity.ConversionJob;
import com.spatialaudio.converter.repository.ConversionJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Deletes finished songs and their job rows after holosound.retention-hours (default 6), every 15 minutes. */
@Component
public class CleanupTask {

    private static final Logger log = LoggerFactory.getLogger(CleanupTask.class);

    private final ConversionJobRepository repo;
    private final StorageService storage;
    private final long retentionHours;

    public CleanupTask(ConversionJobRepository repo, StorageService storage,
                       @Value("${holosound.retention-hours:6}") long retentionHours) {
        this.repo = repo;
        this.storage = storage;
        this.retentionHours = retentionHours;
    }

    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT2M")
    public void purgeOldJobs() {
        Instant cutoff = Instant.now().minus(Duration.ofHours(retentionHours));
        List<ConversionJob> old = repo.findByCreatedAtBefore(cutoff);
        for (ConversionJob j : old) {
            storage.deleteQuietly(j.getOutputPath());
            storage.deleteQuietly(j.getInputPath());
            repo.deleteById(j.getId());
        }
        if (!old.isEmpty()) {
            log.info("Cleanup removed {} old job(s)", old.size());
        }
    }
}
