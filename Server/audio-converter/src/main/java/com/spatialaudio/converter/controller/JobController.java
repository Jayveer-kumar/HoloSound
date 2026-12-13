package com.spatialaudio.converter.controller;

import com.spatialaudio.converter.dto.JobResponse;
import com.spatialaudio.converter.entity.ConversionJob;
import com.spatialaudio.converter.entity.JobStatus;
import com.spatialaudio.converter.exception.ApiException;
import com.spatialaudio.converter.service.JobService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobs;

    public JobController(JobService jobs) {
        this.jobs = jobs;
    }

    /** POST multipart: file=<audio>, effect=3D|8D|16D  ->  202 + job (poll it by id). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<JobResponse> create(@RequestParam("file") MultipartFile file,
                                              @RequestParam("effect") String effect) {
        JobResponse job = jobs.create(file, effect);
        return ResponseEntity.accepted().location(URI.create("/api/jobs/" + job.id())).body(job);
    }

    @GetMapping("/{id}")
    public JobResponse status(@PathVariable String id) {
        return jobs.get(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable String id) {
        ConversionJob job = jobs.find(id);
        if (job.getStatus() != JobStatus.SUCCESS || job.getOutputPath() == null) {
            throw ApiException.conflict("This job is not finished yet.");
        }
        Path file = Path.of(job.getOutputPath());
        if (!Files.isRegularFile(file)) {
            throw ApiException.notFound("The converted file has expired. Please convert again.");
        }
        boolean m4a = "m4a".equals(job.getOutputFormat());
        MediaType type = m4a ? MediaType.parseMediaType("audio/mp4") : MediaType.parseMediaType("audio/wav");
        String name = baseName(job.getOriginalFilename()) + " - " + job.getEffect().label() + "." + job.getOutputFormat();
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(file));
    }

    private static String baseName(String original) {
        String n = original == null ? "song" : original;
        int dot = n.lastIndexOf('.');
        if (dot > 0) {
            n = n.substring(0, dot);
        }
        n = n.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        return n.isEmpty() ? "song" : n;
    }
}
