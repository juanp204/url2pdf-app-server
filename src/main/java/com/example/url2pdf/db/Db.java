package com.example.url2pdf.db;

import com.example.url2pdf.config.Config;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;

public class Db {
    private final HikariDataSource ds;
    public Db(Config c){
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(c.dbUrl);
        hc.setUsername(c.dbUser);
        hc.setPassword(c.dbPass);
        hc.setMaximumPoolSize(10);
        hc.setConnectionTimeout(10_000);
        hc.setIdleTimeout(60_000);
        this.ds = new HikariDataSource(hc);
    }
    public DataSource dataSource(){ return ds; }
}