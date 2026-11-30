package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import model.Showtime;

/** Showtime CRUD and room-conflict checks executed under a serializable transaction. */
public class ShowtimeDAO {
    private static final String SELECT = "SELECT s.ShowtimeID,s.MovieID,m.Title AS MovieTitle,s.RoomID,r.RoomName AS RoomName,"
            + "s.StartTime,s.EndTime,s.BasePrice,s.IsActive FROM dbo.Showtimes s "
            + "JOIN dbo.Movies m ON m.MovieID=s.MovieID JOIN dbo.Rooms r ON r.RoomID=s.RoomID ";

    public List<Showtime> findForMovieOnDate(int movieId, LocalDate date) {
        String sql = SELECT + "WHERE s.MovieID=? AND s.IsActive=1 AND s.StartTime>=? AND s.StartTime<? AND s.StartTime>GETDATE() "
                + "ORDER BY s.StartTime";
        return queryList(sql, p -> {
            p.setInt(1, movieId); p.setTimestamp(2, Timestamp.valueOf(date.atStartOfDay()));
            p.setTimestamp(3, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
        });
    }

    public List<Showtime> search(LocalDate from, LocalDate to, int movieId, int roomId) {
        String sql = SELECT + "WHERE s.StartTime>=? AND s.StartTime<? AND (?=0 OR s.MovieID=?) "
                + "AND (?=0 OR s.RoomID=?) ORDER BY s.StartTime";
        return queryList(sql, p -> {
            p.setTimestamp(1, Timestamp.valueOf(from.atStartOfDay()));
            p.setTimestamp(2, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            p.setInt(3, movieId); p.setInt(4, movieId); p.setInt(5, roomId); p.setInt(6, roomId);
        });
    }

    public Showtime findById(int showtimeId) {
        List<Showtime> rows = queryList(SELECT + "WHERE s.ShowtimeID=?", p -> p.setInt(1, showtimeId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int save(Showtime showtime, int cleanupMinutes) {
        String conflict = "SELECT TOP (1) ShowtimeID FROM dbo.Showtimes WITH (UPDLOCK,HOLDLOCK) "
                + "WHERE RoomID=? AND IsActive=1 AND (?=0 OR ShowtimeID<>?) "
                + "AND ? < DATEADD(MINUTE,?,EndTime) AND DATEADD(MINUTE,?,?) > StartTime";
        try (Connection c = DBConnection.getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            c.setAutoCommit(false);
            if (showtime.getShowtimeId() != 0) {
                int oldMovieId;
                int oldRoomId;
                LocalDateTime oldStart;
                LocalDateTime oldEnd;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT MovieID,RoomID,StartTime,EndTime FROM dbo.Showtimes WITH (UPDLOCK,HOLDLOCK) WHERE ShowtimeID=?")) {
                    p.setInt(1, showtime.getShowtimeId());
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new DatabaseException("Không tìm thấy suất chiếu.");
                        oldMovieId = rs.getInt("MovieID"); oldRoomId = rs.getInt("RoomID");
                        oldStart = rs.getTimestamp("StartTime").toLocalDateTime();
                        oldEnd = rs.getTimestamp("EndTime").toLocalDateTime();
                    }
                }
                boolean hasTickets;
                try (PreparedStatement p = c.prepareStatement("SELECT TOP (1) TicketID FROM dbo.Tickets WITH (HOLDLOCK) WHERE ShowtimeID=?")) {
                    p.setInt(1, showtime.getShowtimeId());
                    try (ResultSet rs = p.executeQuery()) { hasTickets = rs.next(); }
                }
                if (hasTickets && (oldMovieId != showtime.getMovieId() || oldRoomId != showtime.getRoomId()
                        || !oldStart.equals(showtime.getStartTime()) || !oldEnd.equals(showtime.getEndTime()))) {
                    throw new DatabaseException("Không thể đổi phim, phòng hoặc giờ của suất chiếu đã có vé.");
                }
            }
            try (PreparedStatement p = c.prepareStatement(conflict)) {
                p.setInt(1, showtime.getRoomId()); p.setInt(2, showtime.getShowtimeId()); p.setInt(3, showtime.getShowtimeId());
                p.setTimestamp(4, Timestamp.valueOf(showtime.getStartTime())); p.setInt(5, cleanupMinutes);
                p.setInt(6, cleanupMinutes); p.setTimestamp(7, Timestamp.valueOf(showtime.getEndTime()));
                try (ResultSet rs = p.executeQuery()) {
                    if (rs.next()) {
                        c.rollback();
                        throw new DatabaseException("Phòng chiếu đã có suất trùng giờ (cần cách nhau " + cleanupMinutes + " phút để dọn phòng).");
                    }
                }
            }

            int id;
            if (showtime.getShowtimeId() == 0) {
                String sql = "INSERT INTO dbo.Showtimes (MovieID,RoomID,StartTime,EndTime,BasePrice) VALUES (?,?,?,?,?)";
                try (PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    bind(p, showtime); p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("SQL Server did not return the new showtime ID.");
                        id = keys.getInt(1);
                    }
                }
            } else {
                String sql = "UPDATE dbo.Showtimes SET MovieID=?,RoomID=?,StartTime=?,EndTime=?,BasePrice=? WHERE ShowtimeID=?";
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    bind(p, showtime); p.setInt(6, showtime.getShowtimeId());
                    if (p.executeUpdate() != 1) throw new DatabaseException("Không tìm thấy suất chiếu.");
                    id = showtime.getShowtimeId();
                }
            }
            c.commit(); showtime.setShowtimeId(id); return id;
        } catch (SQLException ex) { throw new DatabaseException("lưu suất chiếu", ex); }
    }

    public boolean setActive(int showtimeId, boolean active) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                "UPDATE dbo.Showtimes SET IsActive=? WHERE ShowtimeID=?")) {
            p.setBoolean(1, active); p.setInt(2, showtimeId); return p.executeUpdate() == 1;
        } catch (SQLException ex) { throw new DatabaseException("cập nhật trạng thái suất chiếu", ex); }
    }

    // Xóa suất chiếu
public boolean delete(int showtimeId) {
    try (Connection c = DBConnection.getConnection()) {
        c.setAutoCommit(false);

        try {
            // Kiểm tra suất chiếu có tồn tại không
            try (PreparedStatement p = c.prepareStatement(
                    "SELECT ShowtimeID FROM dbo.Showtimes WHERE ShowtimeID=?")) {
                p.setInt(1, showtimeId);

                try (ResultSet rs = p.executeQuery()) {
                    if (!rs.next()) {
                        c.rollback();
                        return false;
                    }
                }
            }

            // Kiểm tra vé liên quan
            try (PreparedStatement p = c.prepareStatement(
                    "SELECT TOP 1 TicketID FROM dbo.Tickets WHERE ShowtimeID=?")) {
                p.setInt(1, showtimeId);

                try (ResultSet rs = p.executeQuery()) {
                    if (rs.next()) {
                        c.rollback();
                        throw new DatabaseException(
                                "Không thể xóa suất chiếu vì đã có dữ liệu vé.");
                    }
                }
            }

            // Kiểm tra chi tiết vé liên quan
            try (PreparedStatement p = c.prepareStatement(
                    "SELECT TOP 1 DetailID FROM dbo.TicketDetails WHERE ShowtimeID=?")) {
                p.setInt(1, showtimeId);

                try (ResultSet rs = p.executeQuery()) {
                    if (rs.next()) {
                        c.rollback();
                        throw new DatabaseException(
                                "Không thể xóa suất chiếu vì đã có chi tiết vé liên quan.");
                    }
                }
            }

            // Xóa suất chiếu
            try (PreparedStatement p = c.prepareStatement(
                    "DELETE FROM dbo.Showtimes WHERE ShowtimeID=?")) {
                p.setInt(1, showtimeId);

                if (p.executeUpdate() != 1) {
                    c.rollback();
                    return false;
                }
            }

            c.commit();
            return true;

        } catch (Exception ex) {
            c.rollback();

            if (ex instanceof DatabaseException) {
                throw (DatabaseException) ex;
            }

            throw ex;
        }

    } catch (SQLException ex) {
        throw new DatabaseException("xóa suất chiếu", ex);
    }
}

    private List<Showtime> queryList(String sql, Binder binder) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            binder.bind(p);
            try (ResultSet rs = p.executeQuery()) {
                List<Showtime> rows = new ArrayList<>();
                while (rs.next()) rows.add(map(rs));
                return rows;
            }
        } catch (SQLException ex) { throw new DatabaseException("đọc suất chiếu", ex); }
    }

    private static void bind(PreparedStatement p, Showtime s) throws SQLException {
        p.setInt(1, s.getMovieId()); p.setInt(2, s.getRoomId());
        p.setTimestamp(3, Timestamp.valueOf(s.getStartTime())); p.setTimestamp(4, Timestamp.valueOf(s.getEndTime()));
        p.setBigDecimal(5, java.math.BigDecimal.valueOf(s.getBasePrice()));
    }

    private static Showtime map(ResultSet rs) throws SQLException {
        Showtime s = new Showtime(); s.setShowtimeId(rs.getInt("ShowtimeID")); s.setMovieId(rs.getInt("MovieID"));
        s.setMovieTitle(rs.getString("MovieTitle")); s.setRoomId(rs.getInt("RoomID")); s.setRoomName(rs.getString("RoomName"));
        Timestamp start = rs.getTimestamp("StartTime"), end = rs.getTimestamp("EndTime");
        s.setStartTime(start == null ? null : start.toLocalDateTime()); s.setEndTime(end == null ? null : end.toLocalDateTime());
        s.setBasePrice(rs.getBigDecimal("BasePrice").doubleValue()); s.setActive(rs.getBoolean("IsActive")); return s;
    }

    @FunctionalInterface private interface Binder { void bind(PreparedStatement p) throws SQLException; }
}
