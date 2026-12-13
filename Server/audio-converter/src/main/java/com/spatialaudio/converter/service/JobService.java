package com.spatialaudio.converter.service;

import com.spatialaudio.converter.dto.JobResponse;
import com.spatialaudio.converter.entity.ConversionJob;
import com.spatialaudio.converter.entity.EffectType;
import com.spatialaudio.converter.entity.JobStatus;
import com.spatialaudio.converter.exception.ApiException;
import com.spatialaudio.converter.repository.ConversionJobRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.Instant;
import java.util.EnumSet;
import java.util.UUID;

@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final ConversionJobRepository repo;
    private final StorageService storage;
    private final ConversionRunner runner;
    private final int maxQueue;
    private final String outputFormat;

    public JobService(ConversionJobRepository repo, StorageService storage, ConversionRunner runner,
                      @Value("${holosound.max-queue:10}") int maxQueue,
                      @Value("${holosound.output-format:wav}") String outputFormat) {
        this.repo = repo;
        this.storage = storage;
        this.runner = runner;
        this.maxQueue = maxQueue;
        String f = outputFormat.trim().toLowerCase();
        if (!f.equals("wav") && !f.equals("m4a")) {
            throw new IllegalStateException("holosound.output-format must be wav or m4a, not '" + outputFormat + "'");
        }
        this.outputFormat = f;
    }

    @PostConstruct
    void cleanUpAfterRestart() {
        int n = repo.failUnfinished(Instant.now());
        if (n > 0) {
            log.warn("Marked {} unfinished job(s) from the previous run as FAILED", n);
        }
    }

    public JobResponse create(MultipartFile file, String effectRaw) {
        EffectType effect;
        try {
            effect = EffectType.parse(effectRaw);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(e.getMessage());
        }
        long waiting = repo.countByStatusIn(EnumSet.of(JobStatus.PENDING, JobStatus.PROCESSING));
        if (waiting >= maxQueue) {
            throw ApiException.tooMany("The server is busy right now. Please try again in a few minutes.");
        }

        String id = UUID.randomUUID().toString();
        Path saved = storage.saveUpload(id, file);
        String original = file.getOriginalFilename() == null ? "song" : file.getOriginalFilename();
        if (original.length() > 200) {
            original = original.substring(original.length() - 200);
        }
        ConversionJob job = repo.save(new ConversionJob(id, original, effect, saved.toString(), outputFormat));
        runner.run(job.getId());     // @Async: returns immediately
        return JobResponse.from(job);
    }

    public JobResponse get(String id) {
        return JobResponse.from(find(id));
    }

    public ConversionJob find(String id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Job not found (it may have expired)."));
    }
}
