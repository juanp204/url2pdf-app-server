package com.example.url2pdf.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

public class Dao {
    private final DataSource ds;
    public Dao(DataSource ds){ this.ds = ds; }

    public UUID createRequest(UUID userId, List<String> urls) throws SQLException {
        UUID requestId = UUID.randomUUID();
        try(Connection c = ds.getConnection()){
            c.setAutoCommit(false);
            try(PreparedStatement ps = c.prepareStatement(Sql.INSERT_REQUEST)){
                ps.setObject(1, requestId);
                ps.setObject(2, userId);
                ps.executeUpdate();
            }
            try(PreparedStatement ps = c.prepareStatement(Sql.INSERT_ITEM)){
                for(String url: urls){
                    ps.setObject(1, UUID.randomUUID());
                    ps.setObject(2, requestId);
                    ps.setString(3, url);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            c.commit();
        }
        return requestId;
    }

    public List<TaskRow> assignItems(String nodeId, int leaseSeconds, int limit) throws SQLException {
        List<TaskRow> tasks = new ArrayList<>();
        try(Connection c = ds.getConnection()){
            try(PreparedStatement ps = c.prepareStatement(Sql.SELECT_ITEMS_FOR_ASSIGNMENT)){
                ps.setString(1, nodeId);
                ps.setInt(2, leaseSeconds);
                ps.setInt(3, limit);
                try(ResultSet rs = ps.executeQuery()){
                    while(rs.next()){
                        TaskRow t = new TaskRow();
                        t.itemId = (UUID) rs.getObject("id");
                        t.url = rs.getString("url");
                        t.requestId = (UUID) rs.getObject("request_id");
                        tasks.add(t);
                    }
                }
            }
        }
        return tasks;
    }

    public void renewLease(UUID itemId, String nodeId, int leaseSeconds) throws SQLException {
        try(Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(Sql.RENEW_LEASE)){
            ps.setInt(1, leaseSeconds);
            ps.setObject(2, itemId);
            ps.setString(3, nodeId);
            ps.executeUpdate();
        }
    }

    public void markProcessing(UUID itemId, String nodeId) throws SQLException {
        try(Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(Sql.MARK_PROCESSING)){
            ps.setObject(1, itemId);
            ps.setString(2, nodeId);
            ps.executeUpdate();
        }
    }

    public void markCompleted(UUID itemId, String nodeId, String outputPath, String filename) throws SQLException {
        try(Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(Sql.MARK_COMPLETED)){
            ps.setString(1, outputPath);
            ps.setString(2, filename);
            ps.setObject(3, itemId);
            ps.setString(4, nodeId);
            ps.executeUpdate();
        }
    }

    public void markFailed(UUID itemId, String nodeId, String error) throws SQLException {
        try(Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(Sql.MARK_FAILED)){
            ps.setString(1, error);
            ps.setObject(2, itemId);
            ps.setString(3, nodeId);
            ps.executeUpdate();
        }
    }

    public void upsertNode(String nodeId, int capacity) throws SQLException {
        try(Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(Sql.UPSERT_NODE)){
            ps.setString(1, nodeId);
            ps.setInt(2, capacity);
            ps.executeUpdate();
        }
    }

    public List<Map<String,Object>> requestStatus(UUID requestId) throws SQLException {
        List<Map<String,Object>> out = new ArrayList<>();
        try(Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(Sql.SELECT_REQUEST_STATUS)){
            ps.setObject(1, requestId);
            try(ResultSet rs = ps.executeQuery()){
                while(rs.next()){
                    Map<String,Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getObject("id"));
                    row.put("url", rs.getString("url"));
                    row.put("state", rs.getString("state"));
                    row.put("attempts", rs.getInt("attempts"));
                    row.put("output_filename", rs.getString("output_filename"));
                    row.put("output_path", rs.getString("output_path"));
                    row.put("last_error", rs.getString("last_error"));
                    out.add(row);
                }
            }
        }
        return out;
    }

    public RequestUser getRequestAndUserForItem(UUID itemId) throws SQLException {
        try (Connection c = ds.getConnection();
            PreparedStatement ps = c.prepareStatement(Sql.SELECT_REQUEST_AND_USER_BY_ITEM)) {
            ps.setObject(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    RequestUser ru = new RequestUser();
                    ru.requestId = (UUID) rs.getObject("request_id");
                    ru.userId = (UUID) rs.getObject("user_id");
                    return ru;
                } else return null;
            }
        }
    }

    public void saveFileRecord(UUID fileId, UUID requestId, UUID itemId, UUID userId,
                            String originalFilename, String storedPath, String storedFilename, long size) throws SQLException {
        try (Connection c = ds.getConnection();
            PreparedStatement ps = c.prepareStatement(Sql.INSERT_FILE)) {
            ps.setObject(1, fileId);
            ps.setObject(2, requestId);
            ps.setObject(3, itemId);
            ps.setObject(4, userId);
            ps.setString(5, originalFilename);
            ps.setString(6, storedPath);
            ps.setString(7, storedFilename);
            ps.setLong(8, size);
            ps.executeUpdate();
        }
    }

    public List<Map<String,Object>> listFilesByUser(UUID userId) throws SQLException {
        List<Map<String,Object>> out = new ArrayList<>();
        try (Connection c = ds.getConnection();
            PreparedStatement ps = c.prepareStatement(Sql.SELECT_FILES_BY_USER)) {
            ps.setObject(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String,Object> r = new LinkedHashMap<>();
                    r.put("id", rs.getObject("id"));
                    r.put("request_id", rs.getObject("request_id"));
                    r.put("item_id", rs.getObject("item_id"));
                    r.put("original_filename", rs.getString("original_filename"));
                    r.put("stored_path", rs.getString("stored_path"));
                    r.put("stored_filename", rs.getString("stored_filename"));
                    r.put("size", rs.getLong("size"));
                    r.put("created_at", rs.getTimestamp("created_at"));
                    out.add(r);
                }
            }
        }
        return out;
    }

    public Map<String,Object> getFileRecordById(UUID fileId) throws SQLException {
        try (Connection c = ds.getConnection();
            PreparedStatement ps = c.prepareStatement(Sql.SELECT_FILE_BY_ID)) {
            ps.setObject(1, fileId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String,Object> r = new LinkedHashMap<>();
                    r.put("id", rs.getObject("id"));
                    r.put("request_id", rs.getObject("request_id"));
                    r.put("item_id", rs.getObject("item_id"));
                    r.put("user_id", rs.getObject("user_id"));
                    r.put("original_filename", rs.getString("original_filename"));
                    r.put("stored_path", rs.getString("stored_path"));
                    r.put("stored_filename", rs.getString("stored_filename"));
                    r.put("size", rs.getLong("size"));
                    r.put("created_at", rs.getTimestamp("created_at"));
                    return r;
                } else return null;
            }
        }
    }
    // Helper DTO used internally by DAO
    public static class TaskRow {
        public java.util.UUID itemId; public java.util.UUID requestId; public String url;
    }

    // Añadir estos métodos a Dao (usa las constantes SQL anteriores)

    public static class RequestUser {
        public UUID requestId;
        public UUID userId;
    }



}