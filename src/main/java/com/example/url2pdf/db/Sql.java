package com.example.url2pdf.db;

public class Sql {

    public static final String INSERT_REQUEST
            = "INSERT INTO requests(id, user_id, created_at) VALUES (?, ?, now())";

    public static final String INSERT_ITEM
            = "INSERT INTO request_items(id, request_id, url, state, attempts) VALUES (?, ?, ?, 'PENDING', 0)";

    public static final String SELECT_ITEMS_FOR_ASSIGNMENT
            = """
        UPDATE request_items i
        SET state = 'ASSIGNED', assigned_node_id = ?, assigned_at = now(), lease_until = now() + (? || ' seconds')::interval
        WHERE id IN (
          SELECT id FROM request_items
          WHERE state IN ('PENDING','FAILED','EXPIRED')
             OR (state='ASSIGNED' AND lease_until < now())
          ORDER BY created_at ASC
          FOR UPDATE SKIP LOCKED
          LIMIT ?
        )
        RETURNING i.id, i.url, i.request_id
        """;

    public static final String RENEW_LEASE
            = "UPDATE request_items SET lease_until = now() + (? || ' seconds')::interval WHERE id = ? AND assigned_node_id = ?";

    public static final String MARK_PROCESSING
            = "UPDATE request_items SET state='PROCESSING', processing_started_at=now() WHERE id=? AND assigned_node_id=?";

    public static final String MARK_COMPLETED
            = "UPDATE request_items SET state='COMPLETED', completed_at=now(), output_path=?, output_filename=? WHERE id=? AND assigned_node_id=?";

    public static final String MARK_FAILED
            = "UPDATE request_items SET state='FAILED', attempts=attempts+1, last_error=?, last_failed_at=now() WHERE id=? AND assigned_node_id=?";

    public static final String UPSERT_NODE
            = """
              INSERT INTO nodes(node_id, capacity, last_seen, active) VALUES (?, ?, now(), true)
              ON CONFLICT (node_id) DO UPDATE SET capacity=excluded.capacity, last_seen=now(), active=true""";

    public static final String SELECT_REQUEST_STATUS
            = "SELECT id, url, state, attempts, output_filename, output_path, last_error FROM request_items WHERE request_id=? ORDER BY created_at";

    // Añadir estas constantes
    public static final String INSERT_FILE
            = "INSERT INTO files(id, request_id, item_id, user_id, original_filename, stored_path, stored_filename, size, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, now())";

    public static final String SELECT_REQUEST_AND_USER_BY_ITEM
            = "SELECT r.id as request_id, r.user_id as user_id FROM requests r JOIN request_items i ON i.request_id = r.id WHERE i.id = ?";

    public static final String SELECT_FILES_BY_USER
            = "SELECT id, request_id, item_id, original_filename, stored_path, stored_filename, size, created_at FROM files WHERE user_id = ? ORDER BY created_at DESC";

    public static final String SELECT_FILE_BY_ID
            = "SELECT id, request_id, item_id, user_id, original_filename, stored_path, stored_filename, size, created_at FROM files WHERE id = ?";

}
