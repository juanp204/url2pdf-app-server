package com.example.url2pdf;

import com.example.url2pdf.config.Config;
import com.example.url2pdf.db.Db;
import com.example.url2pdf.db.Dao;
import com.example.url2pdf.rmi.NodeCoordinator;
import com.example.url2pdf.rmi.NodeCoordinatorImpl;
import com.example.url2pdf.soap.UrlService;
import com.example.url2pdf.soap.UrlServiceImpl;
import jakarta.xml.ws.Endpoint;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class AppServer {
    public static void main(String[] args) throws Exception {
        Config cfg = new Config();
        Db db = new Db(cfg);
        Dao dao = new Dao(db.dataSource());

        // Start SOAP endpoint
        String soapBase = "http://" + cfg.appHost + ":" + cfg.soapPort + "/soap/UrlService";
        UrlService soapImpl = new UrlServiceImpl(dao);
        Endpoint.publish(soapBase, soapImpl);
        System.out.println("SOAP published at " + soapBase);

        // Start RMI registry and bind coordinator
        Registry reg = LocateRegistry.createRegistry(cfg.rmiPort);
        NodeCoordinator coord = new NodeCoordinatorImpl(dao, cfg);
        reg.rebind("Coordinator", coord);
        System.out.println("RMI Coordinator bound on port " + cfg.rmiPort);

        System.out.printf("Server ready | SOAP %d | RMI %d%n", cfg.soapPort, cfg.rmiPort);
        Thread.currentThread().join();
    }
}