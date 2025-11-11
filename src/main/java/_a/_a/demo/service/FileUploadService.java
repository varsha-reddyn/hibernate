package _a._a.demo.service;
import _a._a.demo.entity.PersonRecord;
import _a._a.demo.repository.PersonRecordRepository;

import _a._a.demo.job.RowError ;
import _a._a.demo.job.UploadJobInfo ;


import _a._a.demo.job.UploadJobStatus;
import _a._a.demo.repository.PersonRecordRepository ;
import _a._a.demo.util.CsvValidators ;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
        import java.nio.charset.StandardCharsets;
import java.util.*;
        import java.util.concurrent.*;

@Service
public class FileUploadService {

    private static final Logger logger = LoggerFactory.getLogger(FileUploadService.class);

    // In-memory job store (for demo). Persist job metadata in DB or Redis in prod.
    private final Map<String, UploadJobInfo> jobs = new ConcurrentHashMap<>();

    // executor for async processing
    private final ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

    private final PersonRecordRepository repo;

    // expected CSV headers (in order or at least present)
    private static final List<String> EXPECTED_HEADERS = Arrays.asList("id", "name", "email", "phone");

    public FileUploadService(PersonRecordRepository repo) {
        this.repo = repo;
    }

    /**
     * Validate content-type and extension and headers synchronously,
     * then submit an async task to process rows (validate rows and save valid ones).
     * Returns jobId immediately.
     */
    public String handleFileUpload(MultipartFile file) throws IOException {
        // basic checks: empty
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        // Validate extension
        String original = file.getOriginalFilename();
        if (original == null || !original.toLowerCase().endsWith(".csv")) {
            throw new IllegalArgumentException("Only .csv files are allowed");
        }

        // Validate MIME type (some clients send text/plain or text/csv)
        String contentType = file.getContentType();
        if (contentType == null ||
                !(contentType.equals("text/csv") || contentType.equals("application/vnd.ms-excel") || contentType.startsWith("text/"))) {
            // be permissive but still check extension; tweak as needed
            throw new IllegalArgumentException("Invalid content type: " + contentType);
        }

        // Parse header synchronously to ensure structure is OK
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            CSVParser parser = CSVFormat.DEFAULT
                    .withFirstRecordAsHeader()
                    .withTrim()
                    .parse(reader);

            Map<String, Integer> headerMap = parser.getHeaderMap();
            if (headerMap == null || headerMap.isEmpty()) {
                throw new IllegalArgumentException("CSV must contain headers");
            }

            // lower-case header names for flexible matching
            Set<String> headersLower = new HashSet<>();
            headerMap.keySet().forEach(h -> headersLower.add(h.trim().toLowerCase()));

            if (!headersLower.containsAll(EXPECTED_HEADERS)) {
                throw new IllegalArgumentException("CSV headers must include: " + EXPECTED_HEADERS);
            }
            // We close parser here; will re-open stream for async processing
        }

        // create job and submit async task
        String jobId = UUID.randomUUID().toString();

        var future = CompletableFuture.runAsync(() -> {
            UploadJobInfo info = new UploadJobInfo(jobId, null); // temp; will set future below
            info.setStatus(UploadJobStatus.IN_PROGRESS);
            jobs.put(jobId, info);

            InputStream is = null;
            try {
                // re-open input stream for reading rows (multipart's stream can be consumed only once)
                is = file.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                CSVParser parser = CSVFormat.DEFAULT.withFirstRecordAsHeader().withTrim().parse(reader);

                long rowNumber = 1; // CSVRecord numbering starts at 1 for first record
                for (CSVRecord record : parser) {
                    rowNumber = record.getRecordNumber(); // record number in file
                    String id = record.get("id");
                    String name = record.get("name");
                    String email = record.get("email");
                    String phone = record.get("phone");

                    // per-row validations
                    List<String> rowErrs = new ArrayList<>();
                    if (!CsvValidators.isNonEmpty(id)) rowErrs.add("id is required");
                    if (!CsvValidators.isNonEmpty(name)) rowErrs.add("name is required");
                    if (!CsvValidators.isNonEmpty(email) || !CsvValidators.isValidEmail(email)) rowErrs.add("email invalid");
                    if (!CsvValidators.isNonEmpty(phone) || !CsvValidators.isValidPhone(phone)) rowErrs.add("phone invalid");

                    if (!rowErrs.isEmpty()) {
                        String rawRow = record.toString();
                        info.addRowError(new RowError(rowNumber, rawRow, String.join("; ", rowErrs)));
                        continue;
                    }

                    // Save valid record (check duplicates by email)
                    try {
                        Optional<_a._a.demo.entity.PersonRecord> existing = repo.findByEmail(email);

                        if (existing.isPresent()) {
                            // decide policy: skip duplicates or update; here we skip but log as error
                            info.addRowError(new RowError(rowNumber, record.toString(), "Duplicate email, skipped"));
                            continue;
                        }
                        PersonRecord pr = new PersonRecord(id, name, email, phone);
                        repo.save(pr);
                        info.incrementSavedCount();
                    } catch (Exception ex) {
                        logger.error("Error saving row {}: {}", rowNumber, ex.getMessage(), ex);
                        info.addRowError(new RowError(rowNumber, record.toString(), "DB save error: " + ex.getMessage()));
                    }
                }

                info.setStatus(UploadJobStatus.COMPLETED);
                info.setFinishedAt(java.time.Instant.now());
            } catch (Exception ex) {
                logger.error("Job {} failed during processing: {}", jobId, ex.getMessage(), ex);
                UploadJobInfo stored = jobs.get(jobId);
                if (stored != null) {
                    stored.setStatus(UploadJobStatus.FAILED);
                    stored.setFinishedAt(java.time.Instant.now());
                    stored.addRowError(new RowError(-1L, "", "Processing failed: " + ex.getMessage()));
                }
            } finally {
                try { if (is != null) is.close(); } catch (IOException ignored) {}
            }
        }, executor);

        // Now attach the future to JobInfo (so callers can inspect it later)
        UploadJobInfo jobInfo = new UploadJobInfo(jobId, future);
        jobInfo.setStatus(UploadJobStatus.IN_PROGRESS);
        jobs.put(jobId, jobInfo);

        // whenComplete: mark finished time & status if not set above
        future.whenComplete((res, ex) -> {
            jobInfo.setFinishedAt(java.time.Instant.now());
            if (ex != null) {
                jobInfo.setStatus(UploadJobStatus.FAILED);
                jobInfo.addRowError(new RowError(-1L, "", "Processing failed: " + ex.getMessage()));
            } else {
                if (jobInfo.getStatus() != UploadJobStatus.COMPLETED) {
                    jobInfo.setStatus(UploadJobStatus.COMPLETED);
                }
            }
        });

        return jobId;
    }

    public UploadJobInfo getJobInfo(String jobId) {
        return jobs.get(jobId);
    }
}