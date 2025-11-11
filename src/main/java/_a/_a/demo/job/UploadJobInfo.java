package _a._a.demo.job;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class UploadJobInfo {
    private final String jobId;
    private UploadJobStatus status;
    private Instant submittedAt;
    private Instant finishedAt;
    private final CompletableFuture<Void> future;

    // per-row validation errors
    private final List<RowError> rowErrors = new ArrayList<>();
    private int savedCount = 0;

    public UploadJobInfo(String jobId, CompletableFuture<Void> future) {
        this.jobId = jobId;
        this.future = future;
        this.status = UploadJobStatus.PENDING;
        this.submittedAt = Instant.now();
    }

    public String getJobId() { return jobId; }
    public UploadJobStatus getStatus() { return status; }
    public void setStatus(UploadJobStatus status) { this.status = status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
    public CompletableFuture<Void> getFuture() { return future; }

    public List<RowError> getRowErrors() { return rowErrors; }
    public void addRowError(RowError err) { this.rowErrors.add(err); }

    public int getSavedCount() { return savedCount; }
    public void incrementSavedCount() { this.savedCount++; }
}