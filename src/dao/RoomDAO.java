package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Room;

/** Room CRUD. A newly created room and its standard 20-seat layout are saved atomically. */
public class RoomDAO {

    public List<Room> findAll(boolean includeHidden) {
        String sql = "SELECT r.RoomID, r.RoomName, r.IsActive, COUNT(s.SeatID) AS SeatCount "
                + "FROM dbo.Rooms r LEFT JOIN dbo.Seats s ON s.RoomID=r.RoomID AND s.IsActive=1 "
                + (includeHidden ? "" : "WHERE r.IsActive=1 ")
                + "GROUP BY r.RoomID,r.RoomName,r.IsActive ORDER BY r.RoomID";

        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            List<Room> rooms = new ArrayList<>();

            while (rs.next()) {
                rooms.add(map(rs));
            }

            return rooms;
        } catch (SQLException ex) {
            throw new DatabaseException("đọc danh sách phòng", ex);
        }
    }

    public Room findById(int roomId) {
        String sql = "SELECT r.RoomID, r.RoomName, r.IsActive, COUNT(s.SeatID) AS SeatCount "
                + "FROM dbo.Rooms r LEFT JOIN dbo.Seats s ON s.RoomID=r.RoomID AND s.IsActive=1 "
                + "WHERE r.RoomID=? GROUP BY r.RoomID,r.RoomName,r.IsActive";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, roomId);

            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DatabaseException("tìm phòng chiếu", ex);
        }
    }

    public int save(Room room) {
        if (room.getRoomId() > 0) {
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement p = c.prepareStatement(
                         "UPDATE dbo.Rooms SET RoomName=? WHERE RoomID=?")) {

                p.setString(1, room.getRoomName());
                p.setInt(2, room.getRoomId());

                if (p.executeUpdate() != 1) {
                    throw new DatabaseException("Không tìm thấy phòng chiếu.");
                }

                return room.getRoomId();
            } catch (SQLException ex) {
                throw new DatabaseException("cập nhật phòng chiếu", ex);
            }
        }

        String insert = "INSERT INTO dbo.Rooms (RoomName) VALUES (?)";

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);

            try (PreparedStatement p = c.prepareStatement(
                    insert, Statement.RETURN_GENERATED_KEYS)) {

                p.setString(1, room.getRoomName());
                p.executeUpdate();

                int id;

                try (ResultSet keys = p.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("SQL Server did not return the new room ID.");
                    }

                    id = keys.getInt(1);
                }

                createDefaultSeats(c, id);

                c.commit();

                room.setRoomId(id);
                room.setSeatCount(20);
                room.setActive(true);

                return id;
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DatabaseException("thêm phòng và tạo ghế", ex);
        }
    }

    public boolean setActive(int roomId, boolean active) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE dbo.Rooms SET IsActive=? WHERE RoomID=?")) {

            p.setBoolean(1, active);
            p.setInt(2, roomId);

            return p.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new DatabaseException("cập nhật trạng thái phòng", ex);
        }
    }

    // Xóa phòng khỏi database
    public boolean delete(int roomId) {
    Connection c = null;

    try {
        c = DBConnection.getConnection();
        c.setAutoCommit(false);

        // Kiểm tra phòng có tồn tại không
        try (PreparedStatement checkRoom = c.prepareStatement(
                "SELECT RoomID FROM dbo.Rooms WHERE RoomID = ?")) {

            checkRoom.setInt(1, roomId);

            try (ResultSet rs = checkRoom.executeQuery()) {
                if (!rs.next()) {
                    c.rollback();
                    return false;
                }
            }
        }

        // Không xóa phòng đã có suất chiếu
        try (PreparedStatement checkShowtime = c.prepareStatement(
                "SELECT TOP 1 ShowtimeID FROM dbo.Showtimes WHERE RoomID = ?")) {

            checkShowtime.setInt(1, roomId);

            try (ResultSet rs = checkShowtime.executeQuery()) {
                if (rs.next()) {
                    c.rollback();
                    throw new DatabaseException(
                            "Không thể xóa phòng vì phòng đã có lịch chiếu.");
                }
            }
        }

        // Xóa ghế thuộc phòng
        try (PreparedStatement deleteSeats = c.prepareStatement(
                "DELETE FROM dbo.Seats WHERE RoomID = ?")) {

            deleteSeats.setInt(1, roomId);
            deleteSeats.executeUpdate();
        }

        // Xóa phòng
        try (PreparedStatement deleteRoom = c.prepareStatement(
                "DELETE FROM dbo.Rooms WHERE RoomID = ?")) {

            deleteRoom.setInt(1, roomId);

            if (deleteRoom.executeUpdate() != 1) {
                c.rollback();
                return false;
            }
        }

        c.commit();
        return true;

    } catch (SQLException ex) {
        if (c != null) {
            try {
                c.rollback();
            } catch (SQLException rollbackEx) {
                ex.addSuppressed(rollbackEx);
            }
        }

        throw new DatabaseException("xóa phòng chiếu", ex);

    } finally {
        if (c != null) {
            try {
                c.setAutoCommit(true);
                c.close();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }
}

    private static void createDefaultSeats(Connection c, int roomId)
            throws SQLException {

        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO dbo.Seats (RoomID, SeatNumber, SeatType, Surcharge) "
                        + "VALUES (?,?,?,?)")) {

            for (char row : new char[]{'A', 'B', 'C', 'D'}) {
                for (int number = 1; number <= 5; number++) {

                    boolean vip = row == 'C' || row == 'D';

                    p.setInt(1, roomId);
                    p.setString(2, row + Integer.toString(number));
                    p.setString(3, vip ? "VIP" : "STANDARD");
                    p.setBigDecimal(
                            4,
                            java.math.BigDecimal.valueOf(vip ? 15000 : 0));

                    p.addBatch();
                }
            }

            p.executeBatch();
        }
    }

    private static Room map(ResultSet rs) throws SQLException {
        Room r = new Room();

        r.setRoomId(rs.getInt("RoomID"));
        r.setRoomName(rs.getString("RoomName"));
        r.setSeatCount(rs.getInt("SeatCount"));
        r.setActive(rs.getBoolean("IsActive"));

        return r;
    }
}