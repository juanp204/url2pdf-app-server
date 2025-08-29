package com.example.url2pdf.rmi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.example.url2pdf.config.Config;
import com.example.url2pdf.db.Dao;
import com.example.url2pdf.model.Dto;

public class NodeCoordinatorImpl extends UnicastRemoteObject implements NodeCoordinator {

    private final Dao dao;
    private final Config cfg;

    public NodeCoordinatorImpl(Dao dao, Config cfg) throws RemoteException {
        super();
        this.dao = dao;
        this.cfg = cfg;
    }

    @Override
    public List<Dto.Task> fetchTasks(String nodeId, int capacity, int want) throws RemoteException {
        try {
            int ask = Math.max(1, Math.min(want, capacity));
            dao.upsertNode(nodeId, capacity);
            var rows = dao.assignItems(nodeId, cfg.leaseSeconds, ask);

            // Devolver lista vacía si no hay tareas
            if (rows.isEmpty()) {
                return java.util.Collections.emptyList();
            }

            List<Dto.Task> tasks = new ArrayList<>();
            for (var r : rows) {
                Dto.Task t = new Dto.Task();
                t.itemId = r.itemId;
                t.url = r.url;
                t.requestId = r.requestId;
                t.leaseSeconds = cfg.leaseSeconds;
                tasks.add(t);
            }
            return tasks;
        } catch (SQLException e) {
            // ENVOLVER la excepción, no dejar que se serialice PSQLException
            throw new RemoteException("Database error in fetchTasks: " + e.getMessage());
        }
    }

    @Override
    public void renewLease(String nodeId, List<java.util.UUID> itemIds) throws RemoteException {
        try {
            for (var id : itemIds) {
                dao.renewLease(id, nodeId, cfg.leaseSeconds);
            }
        } catch (SQLException e) {
            throw new RemoteException("DB error", e);
        }
    }

    @Override
    public void markProcessing(String nodeId, java.util.UUID itemId) throws RemoteException {
        try {
            dao.markProcessing(itemId, nodeId);
        } catch (SQLException e) {
            throw new RemoteException("DB error", e);
        }
    }

    @Override
    public void submitResults(String nodeId, List<Dto.Result> results) throws RemoteException {
        try {
            for (Dto.Result r : results) {
                if (r.success && r.fileContent != null && r.fileContent.length > 0) {
                    // 1) obtener requestId y userId a partir del itemId
                    Dao.RequestUser ru = dao.getRequestAndUserForItem(r.itemId);
                    if (ru == null) {
                        // no debería pasar, marca failed
                        dao.markFailed(r.itemId, nodeId, "missing request/user for item");
                        continue;
                    }

                    // 2) generar fileId y ruta de almacenamiento
                    UUID fileId = UUID.randomUUID();
                    String userFolder = ru.userId.toString();
                    java.nio.file.Path dir = java.nio.file.Paths.get(cfg.storageRoot, "public", userFolder);
                    java.nio.file.Files.createDirectories(dir);

                    // Genera nombre de archivo almacenado (usamos fileId + extensión .pdf)
                    String ext = ".pdf";
                    if (r.originalFilename != null && r.originalFilename.contains(".")) {
                        String[] parts = r.originalFilename.split("\\.");
                        ext = "." + parts[parts.length - 1];
                    }
                    String storedFilename = fileId.toString() + ext;
                    java.nio.file.Path out = dir.resolve(storedFilename);

                    // 3) escribir bytes en disco
                    java.nio.file.Files.write(out, r.fileContent);

                    // 4) registrar en DB (metadatos)
                    dao.saveFileRecord(fileId, ru.requestId, r.itemId, ru.userId,
                            r.originalFilename == null ? storedFilename : r.originalFilename,
                            dir.toString(), storedFilename, r.fileSize > 0 ? r.fileSize : r.fileContent.length);

                    // 5) marcar item como completed indicando path/filename
                    dao.markCompleted(r.itemId, nodeId, dir.toString(), storedFilename);
                } else {
                    // fallo
                    dao.markFailed(r.itemId, nodeId, r.error == null ? "unknown" : r.error);
                }
            }
        } catch (SQLException | java.io.IOException e) {
            throw new RemoteException("DB/IO error saving results", e);
        }
    }

}
