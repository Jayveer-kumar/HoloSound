package com.spatialaudio.converter.repository;

import com.spatialaudio.converter.entity.ConversionJob;
import com.spatialaudio.converter.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;

/**
 * NOTE: the queries below never contain a package name or an enum literal. Statuses are passed as
 * parameters, so the queries keep working no matter which package this project lives in.
 */
public interface ConversionJobRepository extends JpaRepository<ConversionJob, String> {

    long countByStatusIn(Collection<JobStatus> statuses);

    List<ConversionJob> findByCreatedAtBefore(Instant cutoff);

    /** Progress ping from the worker thread. Direct UPDATE, so no entity is loaded or locked. */
    @Transactional
    @Modifying
    @Query("update ConversionJob j set j.status = :status, j.progress = :progress, j.message = :message, "
            + "j.updatedAt = :now where j.id = :id")
    int updateProgress(@Param("id") String id, @Param("status") JobStatus status,
                       @Param("progress") int progress, @Param("message") String message,
                       @Param("now") Instant now);

    @Transactional
    @Modifying
    @Query("update ConversionJob j set j.status = :status, j.progress = 100, j.message = 'Done', "
            + "j.outputPath = :outputPath, j.updatedAt = :now where j.id = :id")
    int setSuccess(@Param("id") String id, @Param("status") JobStatus status,
                   @Param("outputPath") String outputPath, @Param("now") Instant now);

    @Transactional
    @Modifying
    @Query("update ConversionJob j set j.status = :status, j.message = 'Failed', j.errorMessage = :error, "
            + "j.updatedAt = :now where j.id = :id")
    int setFailed(@Param("id") String id, @Param("status") JobStatus status,
                  @Param("error") String error, @Param("now") Instant now);

    @Transactional
    @Modifying
    @Query("update ConversionJob j set j.status = :failed, j.message = 'Failed', j.errorMessage = :error, "
            + "j.updatedAt = :now where j.status in :unfinished")
    int setFailedWhereStatusIn(@Param("failed") JobStatus failed, @Param("unfinished") Collection<JobStatus> unfinished,
                               @Param("error") String error, @Param("now") Instant now);

    // ---- convenience methods used by the services (same names as before) ----

    @Transactional
    default int markSuccess(String id, String outputPath, Instant now) {
        return setSuccess(id, JobStatus.SUCCESS, outputPath, now);
    }

    @Transactional
    default int markFailed(String id, String error, Instant now) {
        return setFailed(id, JobStatus.FAILED, error, now);
    }

    /** After a crash / restart nothing is processing any more, so unfinished jobs can never complete. */
    @Transactional
    default int failUnfinished(Instant now) {
        return setFailedWhereStatusIn(JobStatus.FAILED, EnumSet.of(JobStatus.PENDING, JobStatus.PROCESSING),
                "Server restarted while this job was running. Please upload again.", now);
    }
}