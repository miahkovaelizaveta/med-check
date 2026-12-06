package by.bsuir.medcheck.server.config;

import by.bsuir.medcheck.common.exception.ConfigurationException;

import java.util.Objects;

public final class ServerConfig {

    private final String host;
    private final int port;
    private final int threadPoolSize;
    private final int socketTimeoutMs;
    private final int maxFrameSizeBytes;
    private final String catalogVersion;
    private final String dbUrl;
    private final String dbUsername;
    private final String dbPassword;
    private final int dbPoolSize;
    private final boolean hibernateShowSql;
    private final String hibernateHbm2ddlAuto;

    private ServerConfig(Builder builder) {
        this.host = builder.host;
        this.port = builder.port;
        this.threadPoolSize = builder.threadPoolSize;
        this.socketTimeoutMs = builder.socketTimeoutMs;
        this.maxFrameSizeBytes = builder.maxFrameSizeBytes;
        this.catalogVersion = builder.catalogVersion;
        this.dbUrl = builder.dbUrl;
        this.dbUsername = builder.dbUsername;
        this.dbPassword = builder.dbPassword;
        this.dbPoolSize = builder.dbPoolSize;
        this.hibernateShowSql = builder.hibernateShowSql;
        this.hibernateHbm2ddlAuto = builder.hibernateHbm2ddlAuto;
        validate();
    }

    private void validate() {
        if (host == null || host.isBlank()) {
            throw new ConfigurationException("server.host must not be blank");
        }
        if (port < 1 || port > 65535) {
            throw new ConfigurationException("server.port must be in range 1..65535, got: " + port);
        }
        if (threadPoolSize < 1) {
            throw new ConfigurationException("server.threadPoolSize must be >= 1");
        }
        if (socketTimeoutMs < 1000) {
            throw new ConfigurationException("server.socketTimeoutMs must be >= 1000");
        }
        if (maxFrameSizeBytes < 1024) {
            throw new ConfigurationException("server.maxFrameSizeBytes must be >= 1024");
        }
        if (catalogVersion == null || catalogVersion.isBlank()) {
            throw new ConfigurationException("server.catalogVersion must not be blank");
        }
        if (dbUrl == null || dbUrl.isBlank()) {
            throw new ConfigurationException("db.url must not be blank");
        }
        if (dbUsername == null || dbUsername.isBlank()) {
            throw new ConfigurationException("db.username must not be blank");
        }
        if (dbPassword == null) {
            throw new ConfigurationException("db.password must not be null");
        }
        if (dbPoolSize < 1) {
            throw new ConfigurationException("db.poolSize must be >= 1");
        }
        if (hibernateHbm2ddlAuto == null || hibernateHbm2ddlAuto.isBlank()) {
            throw new ConfigurationException("hibernate.hbm2ddlAuto must not be blank");
        }
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public int getThreadPoolSize() {
        return threadPoolSize;
    }

    public int getSocketTimeoutMs() {
        return socketTimeoutMs;
    }

    public int getMaxFrameSizeBytes() {
        return maxFrameSizeBytes;
    }

    public String getCatalogVersion() {
        return catalogVersion;
    }

    public String getDbUrl() {
        return dbUrl;
    }

    public String getDbUsername() {
        return dbUsername;
    }

    public String getDbPassword() {
        return dbPassword;
    }

    public int getDbPoolSize() {
        return dbPoolSize;
    }

    public boolean isHibernateShowSql() {
        return hibernateShowSql;
    }

    public String getHibernateHbm2ddlAuto() {
        return hibernateHbm2ddlAuto;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String host = "0.0.0.0";
        private int port = 9090;
        private int threadPoolSize = 16;
        private int socketTimeoutMs = 30_000;
        private int maxFrameSizeBytes = 2 * 1024 * 1024;
        private String catalogVersion = "v1.0-edu-test";
        private String dbUrl = "jdbc:postgresql://localhost:5432/medcheck_db";
        private String dbUsername = "medcheck";
        private String dbPassword = "";
        private int dbPoolSize = 10;
        private boolean hibernateShowSql = false;
        private String hibernateHbm2ddlAuto = "validate";

        private Builder() {
        }

        public Builder host(String host) {
            this.host = Objects.requireNonNull(host);
            return this;
        }

        public Builder port(int port) {
            this.port = port;
            return this;
        }

        public Builder threadPoolSize(int threadPoolSize) {
            this.threadPoolSize = threadPoolSize;
            return this;
        }

        public Builder socketTimeoutMs(int socketTimeoutMs) {
            this.socketTimeoutMs = socketTimeoutMs;
            return this;
        }

        public Builder maxFrameSizeBytes(int maxFrameSizeBytes) {
            this.maxFrameSizeBytes = maxFrameSizeBytes;
            return this;
        }

        public Builder catalogVersion(String catalogVersion) {
            this.catalogVersion = Objects.requireNonNull(catalogVersion);
            return this;
        }

        public Builder dbUrl(String dbUrl) {
            this.dbUrl = Objects.requireNonNull(dbUrl);
            return this;
        }

        public Builder dbUsername(String dbUsername) {
            this.dbUsername = Objects.requireNonNull(dbUsername);
            return this;
        }

        public Builder dbPassword(String dbPassword) {
            this.dbPassword = dbPassword;
            return this;
        }

        public Builder dbPoolSize(int dbPoolSize) {
            this.dbPoolSize = dbPoolSize;
            return this;
        }

        public Builder hibernateShowSql(boolean hibernateShowSql) {
            this.hibernateShowSql = hibernateShowSql;
            return this;
        }

        public Builder hibernateHbm2ddlAuto(String hibernateHbm2ddlAuto) {
            this.hibernateHbm2ddlAuto = Objects.requireNonNull(hibernateHbm2ddlAuto);
            return this;
        }

        public ServerConfig build() {
            return new ServerConfig(this);
        }
    }
}