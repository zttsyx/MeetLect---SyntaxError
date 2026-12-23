package database;
import java.sql.*;
import java.util.*;

public class Database {
    static final String URL = "jdbc:mysql://localhost:3306/meetlect";
    static final String USER = "root", PASS = ""; // change to your MySQL password

    static PreparedStatement prepare(Connection c, String sql, Object... a) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < a.length; i++) p.setObject(i + 1, a[i]);
        return p;
    }
    public static List<Map<String, Object>> query(String sql, Object... a) throws SQLException {
        try (Connection c = DriverManager.getConnection(URL, USER, PASS); ResultSet r = prepare(c, sql, a).executeQuery()) {
            List<Map<String, Object>> list = new ArrayList<>();
            while (r.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= r.getMetaData().getColumnCount(); i++)
                    row.put(r.getMetaData().getColumnLabel(i), r.getObject(i));
                list.add(row);
            }
            return list;
        }
    }
    // returns the new ID for inserts, otherwise the number of rows changed
    public static int update(String sql, Object... a) throws SQLException {
        try (Connection c = DriverManager.getConnection(URL, USER, PASS)) {
            PreparedStatement p = prepare(c, sql, a);
            int n = p.executeUpdate();
            ResultSet k = p.getGeneratedKeys();
            return k.next() ? k.getInt(1) : n;
        }
    }
}
