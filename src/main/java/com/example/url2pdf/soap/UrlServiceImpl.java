package com.example.url2pdf.soap;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.example.url2pdf.db.Dao;
import com.example.url2pdf.model.Dto;

import jakarta.jws.WebService;

@WebService(
    endpointInterface = "com.example.url2pdf.soap.UrlService",
    serviceName = "UrlService"
)

public class UrlServiceImpl implements UrlService {

    private final Dao dao;

    public UrlServiceImpl(Dao dao) {
        this.dao = dao;
    }

    @Override
    public Dto.SubmitResponseDto submit(UUID userId, List<String> urls) throws SQLException {
        if (userId == null) {
            throw new IllegalArgumentException("userId required");
        }
        if (urls == null || urls.isEmpty()) {
            throw new IllegalArgumentException("urls required");
        }
        UUID reqId = dao.createRequest(userId, urls);
        Dto.SubmitResponseDto r = new Dto.SubmitResponseDto();
        r.requestId = reqId;
        return r;
    }

    @Override
    public Dto.RequestStatusResponse status(UUID requestId) throws SQLException {
        Dto.RequestStatusResponse r = new Dto.RequestStatusResponse();
        r.requestId = requestId;
        var rows = dao.requestStatus(requestId);
        r.items = new ArrayList<>();
        for (var row : rows) {
            Dto.ItemStatus is = new Dto.ItemStatus();
            is.itemId = (UUID) row.get("id");
            is.url = (String) row.get("url");
            is.state = (String) row.get("state");
            is.attempts = (Integer) row.get("attempts");
            is.filename = (String) row.get("output_filename");
            is.path = (String) row.get("output_path");
            is.lastError = (String) row.get("last_error");
            r.items.add(is);
        }
        return r;
    }

    // En la implementación UrlServiceImpl (constructor ya tiene Dao dao)
    @Override
    public java.util.List<Dto.FileInfo> listFiles(UUID userId) throws SQLException {
        var rows = dao.listFilesByUser(userId);
        List<Dto.FileInfo> out = new ArrayList<>();
        for (var r : rows) {
            Dto.FileInfo fi = new Dto.FileInfo();
            fi.fileId = (UUID) r.get("id");
            fi.requestId = (UUID) r.get("request_id");
            fi.itemId = (UUID) r.get("item_id");
            fi.userId = userId;
            fi.originalFilename = (String) r.get("original_filename");
            fi.storedFilename = (String) r.get("stored_filename");
            fi.storedPath = (String) r.get("stored_path");
            fi.size = ((Number) r.get("size")).longValue();
            fi.createdAt = ((java.sql.Timestamp) r.get("created_at")).toInstant();
            out.add(fi);
        }
        return out;
    }

    @Override
    public Dto.FilePayload downloadFile(UUID fileId) throws Exception {
        var rec = dao.getFileRecordById(fileId);
        if (rec == null) {
            throw new IllegalArgumentException("file not found");
        }
        String storedPath = (String) rec.get("stored_path");
        String storedFilename = (String) rec.get("stored_filename");
        java.nio.file.Path p = java.nio.file.Paths.get(storedPath, storedFilename);
        if (!java.nio.file.Files.exists(p)) {
            throw new java.io.FileNotFoundException("file missing on disk: " + p);
        }

        byte[] content = java.nio.file.Files.readAllBytes(p);
        Dto.FilePayload payload = new Dto.FilePayload();
        payload.fileId = fileId;
        payload.content = content;
        payload.filename = (String) rec.get("original_filename");
        payload.size = ((Number) rec.get("size")).longValue();
        return payload;
    }

}
