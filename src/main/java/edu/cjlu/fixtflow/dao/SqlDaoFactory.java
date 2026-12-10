package edu.cjlu.fixtflow.dao;

import java.sql.Connection;
import java.util.Objects;

/**
 * Factory that keeps all DAOs for one transaction on the same connection.
 */
public final class SqlDaoFactory {

    private final Connection connection;

    public SqlDaoFactory(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection must not be null");
    }

    public VisitorDao visitors() {
        return new DerbyVisitorDao(connection);
    }

    public RepairerDao repairers() {
        return new DerbyRepairerDao(connection);
    }

    public RepairSessionDao sessions() {
        return new DerbyRepairSessionDao(connection);
    }

    public RepairJobDao jobs() {
        return new DerbyRepairJobDao(connection);
    }
}
