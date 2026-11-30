package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.User;
import util.PasswordUtil;

/** Database operations for dbo.Users. Password hashes never enter the User model. */
public class UserDAO {
    public enum LoginStatus { AUTHENTICATED, INVALID_CREDENTIALS, INACTIVE }

    public static final class LoginResult {
        private final LoginStatus status;
        private final User user;
        private LoginResult(LoginStatus status, User user) { this.status = status; this.user = user; }
        public LoginStatus getStatus() { return status; }
        public User getUser() { return user; }
    }

    public List<User> findAll(boolean includeAdmins) {
        String sql = "SELECT UserID, Username, FullName, Phone, Role, IsActive FROM dbo.Users"
                + (includeAdmins ? "" : " WHERE Role <> 'ADMIN'") + " ORDER BY UserID";
        try (Connection c = DBConnection.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            List<User> users = new ArrayList<>();
            while (rs.next()) users.add(map(rs));
            return users;
        } catch (SQLException ex) { throw new DatabaseException("đọc danh sách người dùng", ex); }
    }

    public List<User> search(String keyword) {
        String term = keyword == null ? "" : keyword.trim();
        String sql = "SELECT UserID, Username, FullName, Phone, Role, IsActive FROM dbo.Users "
                + "WHERE Role <> 'ADMIN' AND (? = '' OR CONVERT(VARCHAR(20), UserID) = ? "
                + "OR Username LIKE ? OR FullName LIKE ?) ORDER BY UserID";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, term); p.setString(2, term); p.setString(3, "%" + term + "%"); p.setString(4, "%" + term + "%");
            try (ResultSet rs = p.executeQuery()) {
                List<User> users = new ArrayList<>();
                while (rs.next()) users.add(map(rs));
                return users;
            }
        } catch (SQLException ex) { throw new DatabaseException("tìm người dùng", ex); }
    }

    public User findById(int userId) {
        return queryOne("SELECT UserID, Username, FullName, Phone, Role, IsActive FROM dbo.Users WHERE UserID = ?",
                p -> p.setInt(1, userId));
    }

    public User findByUsername(String username) {
        return queryOne("SELECT UserID, Username, FullName, Phone, Role, IsActive FROM dbo.Users WHERE Username = ?",
                p -> p.setString(1, username));
    }

    public LoginResult authenticate(String username, String password) {
        String sql = "SELECT UserID, Username, FullName, Phone, Role, IsActive, PasswordHash "
                + "FROM dbo.Users WHERE Username = ?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next() || !PasswordUtil.verify(password, rs.getString("PasswordHash"))) {
                    return new LoginResult(LoginStatus.INVALID_CREDENTIALS, null);
                }
                User user = map(rs);
                if (!user.isActive()) return new LoginResult(LoginStatus.INACTIVE, null);
                return new LoginResult(LoginStatus.AUTHENTICATED, user);
            }
        } catch (SQLException ex) { throw new DatabaseException("xác thực tài khoản", ex); }
    }

    public int insert(User user, String passwordHash) {
        String sql = "INSERT INTO dbo.Users (Username, PasswordHash, FullName, Phone, Role) "
                + "VALUES (?, ?, ?, ?, 'CUSTOMER')";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, user.getUsername()); p.setString(2, passwordHash); p.setString(3, user.getFullName());
            p.setString(4, user.getPhone()); p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("SQL Server did not return the new user ID.");
                user.setUserId(keys.getInt(1)); return user.getUserId();
            }
        } catch (SQLException ex) { throw new DatabaseException("thêm tài khoản", ex); }
    }

    public boolean updateProfile(int userId, String fullName, String phone) {
        String sql = "UPDATE dbo.Users SET FullName = ?, Phone = ? WHERE UserID = ?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, fullName); p.setString(2, phone); p.setInt(3, userId); return p.executeUpdate() == 1;
        } catch (SQLException ex) { throw new DatabaseException("cập nhật hồ sơ người dùng", ex); }
    }

    public boolean setActive(int userId, boolean active) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                "UPDATE dbo.Users SET IsActive = ? WHERE UserID = ? AND Role <> 'ADMIN'")) {
            p.setBoolean(1, active); p.setInt(2, userId); return p.executeUpdate() == 1;
        } catch (SQLException ex) { throw new DatabaseException("cập nhật trạng thái người dùng", ex); }
    }

    public boolean softDelete(int userId) { return setActive(userId, false); }

    public boolean changePassword(int userId, String oldPassword, String newPasswordHash) {
        String select = "SELECT PasswordHash FROM dbo.Users WITH (UPDLOCK, ROWLOCK) WHERE UserID = ?";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement(select)) {
                p.setInt(1, userId);
                try (ResultSet rs = p.executeQuery()) {
                    if (!rs.next() || !PasswordUtil.verify(oldPassword, rs.getString(1))) { c.rollback(); return false; }
                }
            }
            try (PreparedStatement p = c.prepareStatement("UPDATE dbo.Users SET PasswordHash = ? WHERE UserID = ?")) {
                p.setString(1, newPasswordHash); p.setInt(2, userId);
                boolean updated = p.executeUpdate() == 1; c.commit(); return updated;
            } catch (SQLException ex) { c.rollback(); throw ex; }
        } catch (SQLException ex) { throw new DatabaseException("đổi mật khẩu", ex); }
    }

    private User queryOne(String sql, SqlBinder binder) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            binder.bind(p);
            try (ResultSet rs = p.executeQuery()) { return rs.next() ? map(rs) : null; }
        } catch (SQLException ex) { throw new DatabaseException("tìm người dùng", ex); }
    }

    private static User map(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("UserID")); user.setUsername(rs.getString("Username"));
        user.setFullName(rs.getString("FullName")); user.setPhone(rs.getString("Phone"));
        user.setRole(rs.getString("Role")); user.setActive(rs.getBoolean("IsActive"));
        return user;
    }

    @FunctionalInterface private interface SqlBinder { void bind(PreparedStatement statement) throws SQLException; }
}
