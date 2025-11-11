package _a._a.demo.controller;

import _a._a.demo.job.UploadJobInfo ;
import _a._a.demo.service.FileUploadService ;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
        import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    private final FileUploadService svc;

    public FileUploadController(FileUploadService svc) {
        this.svc = svc;
    }

    /**
     * Upload CSV file. Validates file type/headers synchronously, then processes rows asynchronously.
     * Returns jobId immediately (202 Accepted).
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadCsv(@RequestParam("file") MultipartFile file) {
        try {
            String jobId = svc.handleFileUpload(file);
            Map<String, String> resp = new HashMap<>();
            resp.put("jobId", jobId);
            resp.put("message", "File accepted and processing started");
            return ResponseEntity.accepted().body(resp);
        } catch (IllegalArgumentException ex) {
            Map<String, String> bad = new HashMap<>();
            bad.put("error", ex.getMessage());
            return ResponseEntity.badRequest().body(bad);
        } catch (Exception ex) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Failed to process file: " + ex.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    /**
     * Check job status and retrieve validation errors and saved count
     */
    @GetMapping("/{jobId}/status")
    public ResponseEntity<Object> jobStatus(@PathVariable String jobId) {
        UploadJobInfo info = svc.getJobInfo(jobId);
        if (info == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Job not found"));
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("jobId", info.getJobId());
        resp.put("status", info.getStatus());
        resp.put("submittedAt", info.getSubmittedAt());
        resp.put("finishedAt", info.getFinishedAt());
        resp.put("savedCount", info.getSavedCount());
        resp.put("rowErrors", info.getRowErrors());
        return ResponseEntity.ok(resp);
    }
}