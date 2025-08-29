package com.example.url2pdf.config;

public class Config {
    public final String dbUrl = getenv("DB_URL", "jdbc:postgresql://localhost:5432/url2pdf");
    public final String dbUser = getenv("DB_USER", "postgres");
    public final String dbPass = getenv("DB_PASS", "secret123");
    public final String appHost = getenv("APP_HOST", "0.0.0.0");
    public final int soapPort = Integer.parseInt(getenv("SOAP_PORT", "8080"));
    public final int rmiPort = Integer.parseInt(getenv("RMI_PORT", "1099"));
    public final int leaseSeconds = Integer.parseInt(getenv("LEASE_SECONDS", "120"));
    public final String storageRoot = getenv("STORAGE_ROOT", "./storage");

    private static String getenv(String k, String def){
        String v = System.getenv(k);
        return (v==null || v.isBlank())? def : v;
    }
}
