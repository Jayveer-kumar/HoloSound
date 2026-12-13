package com.spatialaudio.converter.service;

import com.spatialaudio.converter.audio.AudioEngine;
import com.spatialaudio.converter.audio.AudioSanitizer;
import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.codec.JavaCvCodec;
import com.spatialaudio.converter.audio.codec.WavIO;
import com.spatialaudio.converter.entity.ConversionJob;
import com.spatialaudio.converter.entity.EffectType;
import com.spatialaudio.converter.entity.JobStatus;
import com.spatialaudio.converter.repository.ConversionJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Instant;

/**
 * Runs one conversion on the "conversionExecutor" thread. Separate bean from JobService on purpose:
 * @Async only works when the call goes through the Spring proxy of ANOTHER bean.
 */
@Component
public class ConversionRunner {

    private static final Logger log = LoggerFactory.getLogger(ConversionRunner.class);

    private final ConversionJobRepository repo;
    private final StorageService storage;
    private final AudioEngine engine;
    private final int maxMinutes;
    private final boolean dumpDecoded;

    public ConversionRunner(ConversionJobRepository repo, StorageService storage, AudioEngine engine,
                            @Value("${holosound.max-duration-minutes:8}") int maxMinutes,
                            @Value("${holosound.debug-dump-decoded:false}") boolean dumpDecoded) {
        this.repo = repo;
        this.storage = storage;
        this.engine = engine;
        this.maxMinutes = maxMinutes;
        this.dumpDecoded = dumpDecoded;
    }

    @Async("conversionExecutor")
    public void run(String jobId) {
        ConversionJob job = repo.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }
        long started = System.currentTimeMillis();
        try {
            update(jobId, 1, "Reading your song");
            Stereo input = JavaCvCodec.decode(Path.of(job.getInputPath()));
            int sr = JavaCvCodec.SAMPLE_RATE;

            AudioSanitizer.Stats in = AudioSanitizer.sanitize(input);
            log.info("Job {} [{}] decoded: {} | {}", jobId, AudioEngine.BUILD, in, AudioSanitizer.profile(input, sr, 10));
            if (in.repaired() > 0) {
                log.warn("Job {}: the decoder produced {} invalid samples; they were repaired", jobId, in.repaired());
            }
            int totalSecs = input.length() / sr;
            if (in.isSilent() || (totalSecs >= 10 && AudioSanitizer.silentSeconds(input, sr) > totalSecs * 0.6)) {
                throw new IllegalArgumentException(
                        "This file decoded as (mostly) silence. It may be corrupted or protected. Try another file.");
            }
            if (dumpDecoded) {
                Path dump = storage.outputPath(jobId + "-decoded", "wav");
                WavIO.write(dump, input, sr);
                log.info("Job {}: decoded input saved for debugging at {}", jobId, dump);
            }

            double minutes = input.length() / (double) sr / 60.0;
            if (minutes > maxMinutes) {
                throw new IllegalArgumentException(String.format(
                        "Song is %.1f minutes long. The limit is %d minutes.", minutes, maxMinutes));
            }

            if (job.getEffect() == EffectType.SIXTEEN_D && !engine.separator().isAiQuality()) {
                log.warn("Job {}: 16D is running WITHOUT the Demucs model (low-quality fallback)", jobId);
            }

            Stereo result = engine.process(input, sr, job.getEffect(), throttled(jobId, 3, 92));
            input = null; // let the GC reclaim the big arrays before encoding

            AudioSanitizer.Stats out = AudioSanitizer.measure(result);
            log.info("Job {} result: {} | {}", jobId, out, AudioSanitizer.profile(result, sr, 10));
            if (out.isSilent()) {
                throw new IllegalStateException("Converted audio is silent although the input was not");
            }

            update(jobId, 94, "Saving");
            Path file = storage.outputPath(jobId, job.getOutputFormat());
            if ("m4a".equals(job.getOutputFormat())) {
                JavaCvCodec.encodeM4a(result, file, 256_000);
            } else {
                WavIO.write(file, result, sr);
            }
            repo.markSuccess(jobId, file.toString(), Instant.now());
            log.info("Job {} ({}) finished in {} ms", jobId, job.getEffect().label(), System.currentTimeMillis() - started);
        } catch (IllegalArgumentException e) {
            repo.markFailed(jobId, e.getMessage(), Instant.now());
        } catch (OutOfMemoryError e) {
            log.error("Job {} ran out of memory", jobId, e);
            repo.markFailed(jobId, "This song is too big for the server's memory. Try a shorter song.", Instant.now());
        } catch (Exception e) {
            log.error("Job {} failed", jobId, e);
            repo.markFailed(jobId, "Could not convert this file. Is it a valid audio file?", Instant.now());
        } finally {
            storage.deleteQuietly(job.getInputPath());   // the original upload is not kept
        }
    }

    private void update(String id, int progress, String message) {
        repo.updateProgress(id, JobStatus.PROCESSING, progress, message, Instant.now());
    }

    /** Maps the engine's 0-100 into [from,to] and writes to the DB only when something visible changed. */
    private ProgressListener throttled(String id, int from, int to) {
        final int[] last = {-1};
        final long[] lastTime = {0};
        ProgressListener raw = (percent, message) -> {
            long now = System.currentTimeMillis();
            if (percent != last[0] && (now - lastTime[0] > 700 || percent >= to)) {
                last[0] = percent;
                lastTime[0] = now;
                update(id, percent, message);
            }
        };
        return raw.scaled(from, to);
    }
}
