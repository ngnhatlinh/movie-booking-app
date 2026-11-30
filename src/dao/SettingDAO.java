package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Reads operational settings stored in dbo.Settings. */
public class SettingDAO {
    public int getInt(String key, int fallback) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                "SELECT SettingValue FROM dbo.Settings WHERE SettingKey=?")) {
            p.setString(1, key);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) return fallback;
                try { return Integer.parseInt(rs.getString(1).trim()); }
                catch (NumberFormatException ex) { return fallback; }
            }
        } catch (SQLException ex) { throw new DatabaseException("đọc cấu hình hệ thống", ex); }
    }
}
