package com.spatialaudio.converter.config;

import com.spatialaudio.converter.audio.AudioEngine;
import com.spatialaudio.converter.audio.separation.DemucsOnnxSeparator;
import com.spatialaudio.converter.audio.separation.FallbackSeparator;
import com.spatialaudio.converter.audio.separation.StemSeparator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class AudioEngineConfig {

    private static final Logger log = LoggerFactory.getLogger(AudioEngineConfig.class);

    /**
     * Loads the Demucs ONNX model if the file exists. If it does not (or ONNX Runtime fails to start) the
     * app still boots and 3D / 8D work fully; 16D then uses a rough filter-based fallback and logs a loud warning.
     * Set holosound.require-model=true in production to refuse to start without the real model.
     */
    @Bean(destroyMethod = "close")
    public AudioEngine audioEngine(@Value("${holosound.model-path:models/htdemucs.onnx}") String modelPath,
                                   @Value("${holosound.onnx-threads:0}") int threads,
                                   @Value("${holosound.require-model:false}") boolean requireModel) {
        Path p = Path.of(modelPath).toAbsolutePath();
        int t = threads > 0 ? threads : Math.max(1, Runtime.getRuntime().availableProcessors());
        StemSeparator separator;
        if (Files.isRegularFile(p)) {
            try {
                separator = new DemucsOnnxSeparator(p, t);
                log.info("Demucs model loaded: {} ({} threads)", p, t);
            } catch (Throwable e) {
                if (requireModel) {
                    throw new IllegalStateException("Could not load Demucs model " + p + ": " + e, e);
                }
                log.error("Could not load Demucs model {} - 16D will use the low-quality fallback. Cause: {}", p, e.toString());
                separator = new FallbackSeparator();
            }
        } else {
            if (requireModel) {
                throw new IllegalStateException("Demucs model not found at " + p + " (holosound.require-model=true)");
            }
            log.warn("=====================================================================");
            log.warn(" Demucs model NOT FOUND at {}", p);
            log.warn(" 3D and 8D work normally. 16D will use a LOW-QUALITY fallback.");
            log.warn(" Put htdemucs.onnx there for real voice/instrument separation.");
            log.warn("=====================================================================");
            separator = new FallbackSeparator();
        }
        return new AudioEngine(separator);
    }
}
