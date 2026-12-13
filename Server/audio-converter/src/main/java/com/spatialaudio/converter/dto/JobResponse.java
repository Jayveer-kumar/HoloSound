package com.spatialaudio.converter.dto;

import com.spatialaudio.converter.entity.ConversionJob;
import com.spatialaudio.converter.entity.JobStatus;

/** What the React app sees. Plain record, serialised to JSON by Spring. */
public record JobResponse(
        String id,
        String effect,
        String status,
        int progress,
        String message,
        String error,
        String downloadUrl,
        String createdAt) {

    public static JobResponse from(ConversionJob j) {
        String download = j.getStatus() == JobStatus.SUCCESS ? "/api/jobs/" + j.getId() + "/download" : null;
        return new JobResponse(
                j.getId(),
                j.getEffect().label(),
                j.getStatus().name(),
                j.getProgress(),
                j.getMessage(),
                j.getErrorMessage(),
                download,
                j.getCreatedAt().toString());
    }
}
