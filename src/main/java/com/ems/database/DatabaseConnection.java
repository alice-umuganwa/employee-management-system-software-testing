
package com.ems.database;

import java.sql.*;

public class DatabaseConnection {

    private static final String DEFAULT_URL = "jdbc:sqlite:employee_management.db";

    // Wraps a connection so close() is a no-op (used in tests)
    private static Connection testConnection = null;

    public static void setTestConnection(Connection conn) {
        testConnection = conn == null ? null : new UnclosableConnection(conn);
    }

    public static Connection getConnection() throws SQLException {
        if (testConnection != null) {
            return testConnection;
        }
        String url = System.getProperty("ems.db.url", DEFAULT_URL);
        return DriverManager.getConnection(url);
    }

    /** Delegates everything to the real connection but ignores close(). */
    private static class UnclosableConnection implements Connection {
        private final Connection delegate;
        UnclosableConnection(Connection delegate) { this.delegate = delegate; }

        @Override public void close() { /* intentionally no-op */ }
        @Override public boolean isClosed() throws SQLException { return delegate.isClosed(); }
        @Override public Statement createStatement() throws SQLException { return delegate.createStatement(); }
        @Override public PreparedStatement prepareStatement(String sql) throws SQLException { return delegate.prepareStatement(sql); }
        @Override public CallableStatement prepareCall(String sql) throws SQLException { return delegate.prepareCall(sql); }
        @Override public String nativeSQL(String sql) throws SQLException { return delegate.nativeSQL(sql); }
        @Override public void setAutoCommit(boolean a) throws SQLException { delegate.setAutoCommit(a); }
        @Override public boolean getAutoCommit() throws SQLException { return delegate.getAutoCommit(); }
        @Override public void commit() throws SQLException { delegate.commit(); }
        @Override public void rollback() throws SQLException { delegate.rollback(); }
        @Override public DatabaseMetaData getMetaData() throws SQLException { return delegate.getMetaData(); }
        @Override public void setReadOnly(boolean r) throws SQLException { delegate.setReadOnly(r); }
        @Override public boolean isReadOnly() throws SQLException { return delegate.isReadOnly(); }
        @Override public void setCatalog(String c) throws SQLException { delegate.setCatalog(c); }
        @Override public String getCatalog() throws SQLException { return delegate.getCatalog(); }
        @Override public void setTransactionIsolation(int l) throws SQLException { delegate.setTransactionIsolation(l); }
        @Override public int getTransactionIsolation() throws SQLException { return delegate.getTransactionIsolation(); }
        @Override public SQLWarning getWarnings() throws SQLException { return delegate.getWarnings(); }
        @Override public void clearWarnings() throws SQLException { delegate.clearWarnings(); }
        @Override public Statement createStatement(int r, int c) throws SQLException { return delegate.createStatement(r, c); }
        @Override public PreparedStatement prepareStatement(String s, int r, int c) throws SQLException { return delegate.prepareStatement(s, r, c); }
        @Override public CallableStatement prepareCall(String s, int r, int c) throws SQLException { return delegate.prepareCall(s, r, c); }
        @Override public java.util.Map<String, Class<?>> getTypeMap() throws SQLException { return delegate.getTypeMap(); }
        @Override public void setTypeMap(java.util.Map<String, Class<?>> m) throws SQLException { delegate.setTypeMap(m); }
        @Override public void setHoldability(int h) throws SQLException { delegate.setHoldability(h); }
        @Override public int getHoldability() throws SQLException { return delegate.getHoldability(); }
        @Override public Savepoint setSavepoint() throws SQLException { return delegate.setSavepoint(); }
        @Override public Savepoint setSavepoint(String n) throws SQLException { return delegate.setSavepoint(n); }
        @Override public void rollback(Savepoint s) throws SQLException { delegate.rollback(s); }
        @Override public void releaseSavepoint(Savepoint s) throws SQLException { delegate.releaseSavepoint(s); }
        @Override public Statement createStatement(int r, int c, int h) throws SQLException { return delegate.createStatement(r, c, h); }
        @Override public PreparedStatement prepareStatement(String s, int r, int c, int h) throws SQLException { return delegate.prepareStatement(s, r, c, h); }
        @Override public CallableStatement prepareCall(String s, int r, int c, int h) throws SQLException { return delegate.prepareCall(s, r, c, h); }
        @Override public PreparedStatement prepareStatement(String s, int[] ci) throws SQLException { return delegate.prepareStatement(s, ci); }
        @Override public PreparedStatement prepareStatement(String s, String[] cn) throws SQLException { return delegate.prepareStatement(s, cn); }
        @Override public PreparedStatement prepareStatement(String s, int ag) throws SQLException { return delegate.prepareStatement(s, ag); }
        @Override public Clob createClob() throws SQLException { return delegate.createClob(); }
        @Override public Blob createBlob() throws SQLException { return delegate.createBlob(); }
        @Override public NClob createNClob() throws SQLException { return delegate.createNClob(); }
        @Override public SQLXML createSQLXML() throws SQLException { return delegate.createSQLXML(); }
        @Override public boolean isValid(int t) throws SQLException { return delegate.isValid(t); }
        @Override public void setClientInfo(String n, String v) throws java.sql.SQLClientInfoException { try { delegate.setClientInfo(n, v); } catch (java.sql.SQLClientInfoException e) { throw e; } }
        @Override public void setClientInfo(java.util.Properties p) throws java.sql.SQLClientInfoException { try { delegate.setClientInfo(p); } catch (java.sql.SQLClientInfoException e) { throw e; } }
        @Override public String getClientInfo(String n) throws SQLException { return delegate.getClientInfo(n); }
        @Override public java.util.Properties getClientInfo() throws SQLException { return delegate.getClientInfo(); }
        @Override public Array createArrayOf(String t, Object[] e) throws SQLException { return delegate.createArrayOf(t, e); }
        @Override public Struct createStruct(String t, Object[] a) throws SQLException { return delegate.createStruct(t, a); }
        @Override public void setSchema(String s) throws SQLException { delegate.setSchema(s); }
        @Override public String getSchema() throws SQLException { return delegate.getSchema(); }
        @Override public void abort(java.util.concurrent.Executor e) throws SQLException { delegate.abort(e); }
        @Override public void setNetworkTimeout(java.util.concurrent.Executor e, int ms) throws SQLException { delegate.setNetworkTimeout(e, ms); }
        @Override public int getNetworkTimeout() throws SQLException { return delegate.getNetworkTimeout(); }
        @Override public <T> T unwrap(Class<T> i) throws SQLException { return delegate.unwrap(i); }
        @Override public boolean isWrapperFor(Class<?> i) throws SQLException { return delegate.isWrapperFor(i); }
    }
}
