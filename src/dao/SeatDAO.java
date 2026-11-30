package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Seat;

/** Seat CRUD and per-showtime availability queries. */
public class SeatDAO {
    public List<Seat> findByRoom(int roomId) {
        String sql = "SELECT SeatID, RoomID, SeatNumber, SeatType, Surcharge, IsActive FROM dbo.Seats "
                + "WHERE RoomID=? ORDER BY SeatNumber";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, roomId);
            try (ResultSet rs = p.executeQuery()) {
                List<Seat> seats = new ArrayList<>();
                while (rs.next()) seats.add(map(rs, rs.getBoolean("IsActive") ? "FREE" : "INACTIVE"));
                return seats;
            }
        } catch (SQLException ex) { throw new DatabaseException("đọc sơ đồ ghế", ex); }
    }

    public List<Seat> findByShowtime(int showtimeId) {
        String sql = "SELECT s.SeatID,s.RoomID,s.SeatNumber,s.SeatType,s.Surcharge,s.IsActive,r.IsActive AS RoomActive,"
                + "CASE WHEN s.IsActive=0 OR r.IsActive=0 THEN 'INACTIVE' "
                + "WHEN EXISTS (SELECT 1 FROM dbo.TicketDetails d WHERE d.ShowtimeID=? AND d.SeatID=s.SeatID AND d.IsOccupied=1) "
                + "THEN 'BOOKED' ELSE 'FREE' END AS SeatStatus "
                + "FROM dbo.Showtimes t JOIN dbo.Seats s ON s.RoomID=t.RoomID JOIN dbo.Rooms r ON r.RoomID=s.RoomID "
                + "WHERE t.ShowtimeID=? ORDER BY s.SeatNumber";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, showtimeId); p.setInt(2, showtimeId);
            try (ResultSet rs = p.executeQuery()) {
                List<Seat> seats = new ArrayList<>();
                while (rs.next()) seats.add(map(rs, rs.getString("SeatStatus")));
                return seats;
            }
        } catch (SQLException ex) { throw new DatabaseException("đọc trạng thái ghế theo suất chiếu", ex); }
    }

    public Seat findById(int seatId) {
        String sql = "SELECT SeatID, RoomID, SeatNumber, SeatType, Surcharge, IsActive FROM dbo.Seats WHERE SeatID=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, seatId); try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs, rs.getBoolean("IsActive") ? "FREE" : "INACTIVE") : null;
            }
        } catch (SQLException ex) { throw new DatabaseException("tìm ghế", ex); }
    }

    public int insert(Seat seat) {
        String sql = "INSERT INTO dbo.Seats (RoomID,SeatNumber,SeatType,Surcharge) VALUES (?,?,?,?)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(p, seat); p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("SQL Server did not return the new seat ID.");
                return keys.getInt(1);
            }
        } catch (SQLException ex) { throw new DatabaseException("thêm ghế", ex); }
    }

    public boolean update(Seat seat) {
        String sql = "UPDATE dbo.Seats SET RoomID=?,SeatNumber=?,SeatType=?,Surcharge=? WHERE SeatID=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, seat); p.setInt(5, seat.getSeatId()); return p.executeUpdate() == 1;
        } catch (SQLException ex) { throw new DatabaseException("cập nhật ghế", ex); }
    }

    public boolean setActive(int seatId, boolean active) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(
                "UPDATE dbo.Seats SET IsActive=? WHERE SeatID=?")) {
            p.setBoolean(1, active); p.setInt(2, seatId); return p.executeUpdate() == 1;
        } catch (SQLException ex) { throw new DatabaseException("cập nhật trạng thái ghế", ex); }
    }

    public boolean delete(int seatId) { return setActive(seatId, false); }

    private static void bind(PreparedStatement p, Seat seat) throws SQLException {
        p.setInt(1, seat.getRoomId()); p.setString(2, seat.getSeatNumber()); p.setString(3, seat.getSeatType());
        p.setBigDecimal(4, java.math.BigDecimal.valueOf(seat.getSurcharge()));
    }

    private static Seat map(ResultSet rs, String status) throws SQLException {
        return new Seat(rs.getInt("SeatID"), rs.getInt("RoomID"), rs.getString("SeatNumber"),
                rs.getString("SeatType"), rs.getBigDecimal("Surcharge").doubleValue(), status);
    }
}
