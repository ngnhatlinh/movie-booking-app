package dao;

import db.DBConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import model.Ticket;

/** Booking, seat holds, payment and cancellation operations over dbo.Tickets and related tables. */
public class TicketDAO {
    private static final String TICKET_SELECT = "SELECT t.TicketID,t.TicketCode,t.UserID,t.ShowtimeID,m.Title AS MovieTitle,"
            + "r.RoomName,s.StartTime,t.TotalAmount,t.Status,t.ExpiresAt,t.CreatedAt,t.ConfirmedAt,"
            + "pay.Method AS PaymentMethod FROM dbo.Tickets t JOIN dbo.Showtimes s ON s.ShowtimeID=t.ShowtimeID "
            + "JOIN dbo.Movies m ON m.MovieID=s.MovieID JOIN dbo.Rooms r ON r.RoomID=s.RoomID "
            + "OUTER APPLY (SELECT TOP (1) p.Method FROM dbo.Payments p WHERE p.TicketID=t.TicketID "
            + "AND p.Status IN ('SUCCESS','REFUNDED') ORDER BY p.PaymentID DESC) pay ";

    public List<Ticket> findByUser(int userId) { return find(TICKET_SELECT + "WHERE t.UserID=? ORDER BY t.CreatedAt DESC", userId); }

    public List<Ticket> findAll() { return find(TICKET_SELECT + "ORDER BY t.CreatedAt DESC"); }

    public Ticket findById(int ticketId) {
        List<Ticket> tickets = find(TICKET_SELECT + "WHERE t.TicketID=?", ticketId);
        return tickets.isEmpty() ? null : tickets.get(0);
    }

    public Ticket holdSeats(int userId, int showtimeId, List<Integer> requestedSeatIds, int holdMinutes) {
        if (requestedSeatIds == null || requestedSeatIds.isEmpty()) throw new DatabaseException("Vui lòng chọn ít nhất một ghế.");
        Set<Integer> unique = new HashSet<>(requestedSeatIds);
        if (unique.size() != requestedSeatIds.size()) throw new DatabaseException("Bạn không thể chọn trùng ghế.");

        String showSql = "SELECT s.RoomID,s.StartTime,s.BasePrice,m.Title AS MovieTitle,m.IsActive AS MovieActive,"
                + "r.RoomName,r.IsActive AS RoomActive FROM dbo.Showtimes s WITH (UPDLOCK,HOLDLOCK) "
                + "JOIN dbo.Movies m ON m.MovieID=s.MovieID JOIN dbo.Rooms r ON r.RoomID=s.RoomID "
                + "WHERE s.ShowtimeID=? AND s.IsActive=1";
        try (Connection c = DBConnection.getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            c.setAutoCommit(false);
            try {
                int roomId; String movieTitle; String roomName; LocalDateTime startTime; BigDecimal basePrice;
                try (PreparedStatement p = c.prepareStatement(showSql)) {
                    p.setInt(1, showtimeId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new DatabaseException("Suất chiếu không còn khả dụng.");
                        roomId = rs.getInt("RoomID"); movieTitle = rs.getString("MovieTitle"); roomName = rs.getString("RoomName");
                        startTime = rs.getTimestamp("StartTime").toLocalDateTime(); basePrice = rs.getBigDecimal("BasePrice");
                        if (!rs.getBoolean("MovieActive") || !rs.getBoolean("RoomActive") || !startTime.isAfter(LocalDateTime.now())) {
                            throw new DatabaseException("Suất chiếu này không còn nhận đặt vé.");
                        }
                    }
                }

                String placeholders = String.join(",", java.util.Collections.nCopies(unique.size(), "?"));
                String seatSql = "SELECT SeatID,SeatNumber,SeatType,Surcharge FROM dbo.Seats WITH (UPDLOCK,HOLDLOCK) "
                        + "WHERE RoomID=? AND IsActive=1 AND SeatID IN (" + placeholders + ") ORDER BY SeatNumber";
                List<Integer> seatIds = new ArrayList<>(); List<String> seatNames = new ArrayList<>();
                List<BigDecimal> prices = new ArrayList<>(); BigDecimal total = BigDecimal.ZERO;
                try (PreparedStatement p = c.prepareStatement(seatSql)) {
                    p.setInt(1, roomId); int index = 2; for (int seatId : unique) p.setInt(index++, seatId);
                    try (ResultSet rs = p.executeQuery()) {
                        while (rs.next()) {
                            int seatId = rs.getInt("SeatID"); BigDecimal price = basePrice.add(rs.getBigDecimal("Surcharge"));
                            seatIds.add(seatId); seatNames.add(rs.getString("SeatNumber")); prices.add(price); total = total.add(price);
                        }
                    }
                }
                if (seatIds.size() != unique.size()) throw new DatabaseException("Ghế không thuộc phòng của suất chiếu này hoặc đã ngừng hoạt động.");

                String occupiedSql = "SELECT TOP (1) SeatID FROM dbo.TicketDetails WITH (UPDLOCK,HOLDLOCK) "
                        + "WHERE ShowtimeID=? AND IsOccupied=1 AND SeatID IN (" + placeholders + ")";
                try (PreparedStatement p = c.prepareStatement(occupiedSql)) {
                    p.setInt(1, showtimeId); int index = 2; for (int seatId : unique) p.setInt(index++, seatId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (rs.next()) throw new DatabaseException("Một hoặc nhiều ghế vừa được người khác giữ hoặc đặt. Vui lòng chọn lại.");
                    }
                }

                LocalDateTime now = LocalDateTime.now();
                LocalDateTime expires = now.plusMinutes(holdMinutes);
                if (expires.isAfter(startTime)) expires = startTime;
                String code = "MBK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
                String insert = "INSERT INTO dbo.Tickets (TicketCode,UserID,ShowtimeID,Status,TotalAmount,CreatedAt,ExpiresAt) "
                        + "VALUES (?,?,?,'PENDING',?,GETDATE(),?)";
                int ticketId;
                try (PreparedStatement p = c.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                    p.setString(1, code); p.setInt(2, userId); p.setInt(3, showtimeId); p.setBigDecimal(4, total);
                    p.setTimestamp(5, Timestamp.valueOf(expires)); p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("SQL Server did not return the new ticket ID.");
                        ticketId = keys.getInt(1);
                    }
                }

                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO dbo.TicketDetails (TicketID,ShowtimeID,SeatID,Price,IsOccupied) VALUES (?,?,?,?,1)")) {
                    for (int i = 0; i < seatIds.size(); i++) {
                        p.setInt(1, ticketId); p.setInt(2, showtimeId); p.setInt(3, seatIds.get(i)); p.setBigDecimal(4, prices.get(i)); p.addBatch();
                    }
                    p.executeBatch();
                }
                c.commit();

                Ticket ticket = new Ticket(); ticket.setTicketId(ticketId); ticket.setTicketCode(code); ticket.setUserId(userId);
                ticket.setShowtimeId(showtimeId); ticket.setMovieTitle(movieTitle); ticket.setRoomName(roomName);
                ticket.setStartTime(startTime); ticket.setSeatIds(seatIds); ticket.setSeatNumbers(String.join(", ", seatNames));
                ticket.setTotalAmount(total.doubleValue()); ticket.setStatus("PENDING"); ticket.setExpiresAt(expires);
                ticket.setCreatedAt(now); ticket.setCancellable(false); return ticket;
            } catch (DatabaseException ex) {
                rollback(c); throw ex;
            } catch (SQLException ex) {
                rollback(c);
                if (ex.getErrorCode() == 2601 || ex.getErrorCode() == 2627) {
                    throw new DatabaseException("Một hoặc nhiều ghế vừa được người khác giữ hoặc đặt. Vui lòng chọn lại.");
                }
                throw ex;
            }
        } catch (SQLException ex) { throw new DatabaseException("giữ ghế và tạo vé", ex); }
    }

    public void confirmPayment(int ticketId, String method) {
        String select = "SELECT t.Status,t.ExpiresAt,t.TotalAmount,s.StartTime FROM dbo.Tickets t WITH (UPDLOCK,ROWLOCK) "
                + "JOIN dbo.Showtimes s ON s.ShowtimeID=t.ShowtimeID WHERE t.TicketID=?";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String status; Timestamp expires; BigDecimal amount; Timestamp start;
                try (PreparedStatement p = c.prepareStatement(select)) {
                    p.setInt(1, ticketId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new DatabaseException("Không tìm thấy vé.");
                        status = rs.getString("Status"); expires = rs.getTimestamp("ExpiresAt");
                        amount = rs.getBigDecimal("TotalAmount"); start = rs.getTimestamp("StartTime");
                    }
                }
                if (!"PENDING".equals(status)) throw new DatabaseException("Vé này không còn ở trạng thái chờ thanh toán.");
                if (start == null || !start.toLocalDateTime().isAfter(LocalDateTime.now())) {
                    expireTicket(c, ticketId); c.commit();
                    throw new DatabaseException("Suất chiếu đã bắt đầu, không thể thanh toán vé này.");
                }
                if (expires == null || !expires.toLocalDateTime().isAfter(LocalDateTime.now())) {
                    expireTicket(c, ticketId); c.commit();
                    throw new DatabaseException("Đã hết thời gian giữ ghế. Vui lòng đặt lại.");
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO dbo.Payments (TicketID,Method,Amount,Status,PaidAt) VALUES (?,?,?,'SUCCESS',GETDATE())")) {
                    p.setInt(1, ticketId); p.setString(2, method); p.setBigDecimal(3, amount); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE dbo.Tickets SET Status='CONFIRMED',ExpiresAt=NULL,ConfirmedAt=GETDATE() WHERE TicketID=? AND Status='PENDING'")) {
                    p.setInt(1, ticketId);
                    if (p.executeUpdate() != 1) throw new DatabaseException("Vé vừa được cập nhật ở một phiên khác.");
                }
                c.commit();
            } catch (DatabaseException ex) {
                if (!"Đã hết thời gian giữ ghế. Vui lòng đặt lại.".equals(ex.getMessage())
                        && !"Suất chiếu đã bắt đầu, không thể thanh toán vé này.".equals(ex.getMessage())) rollback(c);
                throw ex;
            } catch (SQLException ex) { rollback(c); throw ex; }
        } catch (SQLException ex) { throw new DatabaseException("xác nhận thanh toán", ex); }
    }

    public void cancel(int ticketId, int userId, int cancelBeforeMinutes) {
        String sql = "SELECT t.UserID,t.Status,s.StartTime FROM dbo.Tickets t WITH (UPDLOCK,ROWLOCK) "
                + "JOIN dbo.Showtimes s ON s.ShowtimeID=t.ShowtimeID WHERE t.TicketID=?";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int owner; String status; LocalDateTime start;
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    p.setInt(1, ticketId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new DatabaseException("Không tìm thấy vé.");
                        owner = rs.getInt("UserID"); status = rs.getString("Status"); start = rs.getTimestamp("StartTime").toLocalDateTime();
                    }
                }
                if (owner != userId) throw new DatabaseException("Bạn không có quyền hủy vé này.");
                if (!"CONFIRMED".equals(status)) throw new DatabaseException("Chỉ hủy được vé đã thanh toán.");
                if (!start.minusMinutes(cancelBeforeMinutes).isAfter(LocalDateTime.now())) {
                    throw new DatabaseException("Chỉ hủy được vé trước giờ chiếu ít nhất " + (cancelBeforeMinutes / 60) + " giờ.");
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE dbo.Tickets SET Status='CANCELLED',CancelledAt=GETDATE() WHERE TicketID=? AND Status='CONFIRMED'")) {
                    p.setInt(1, ticketId); if (p.executeUpdate() != 1) throw new DatabaseException("Vé vừa được cập nhật ở một phiên khác.");
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE dbo.TicketDetails SET IsOccupied=0 WHERE TicketID=?")) { p.setInt(1, ticketId); p.executeUpdate(); }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE dbo.Payments SET Status='REFUNDED',RefundedAt=GETDATE() WHERE TicketID=? AND Status='SUCCESS'")) {
                    p.setInt(1, ticketId); p.executeUpdate();
                }
                c.commit();
            } catch (DatabaseException ex) { rollback(c); throw ex; }
            catch (SQLException ex) { rollback(c); throw ex; }
        } catch (SQLException ex) { throw new DatabaseException("hủy vé", ex); }
    }

    public int expirePending() {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                int count = st.executeUpdate("UPDATE d SET IsOccupied=0 FROM dbo.TicketDetails d JOIN dbo.Tickets t ON t.TicketID=d.TicketID "
                        + "WHERE t.Status='PENDING' AND t.ExpiresAt<=GETDATE() AND d.IsOccupied=1");
                st.executeUpdate("UPDATE dbo.Tickets SET Status='EXPIRED' WHERE Status='PENDING' AND ExpiresAt<=GETDATE()");
                c.commit(); return count;
            } catch (SQLException ex) { rollback(c); throw ex; }
        } catch (SQLException ex) { throw new DatabaseException("giải phóng ghế hết hạn", ex); }
    }

    private List<Ticket> find(String sql, int... parameters) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) p.setInt(i + 1, parameters[i]);
            List<Ticket> tickets = new ArrayList<>();
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) tickets.add(map(rs));
            }
            for (Ticket ticket : tickets) loadSeatDetails(c, ticket);
            return tickets;
        } catch (SQLException ex) { throw new DatabaseException("đọc vé", ex); }
    }

    private static void loadSeatDetails(Connection c, Ticket ticket) throws SQLException {
        String sql = "SELECT d.SeatID,s.SeatNumber FROM dbo.TicketDetails d JOIN dbo.Seats s ON s.SeatID=d.SeatID "
                + "WHERE d.TicketID=? ORDER BY s.SeatNumber";
        List<Integer> ids = new ArrayList<>(); List<String> names = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, ticket.getTicketId());
            try (ResultSet rs = p.executeQuery()) { while (rs.next()) { ids.add(rs.getInt(1)); names.add(rs.getString(2)); } }
        }
        ticket.setSeatIds(ids); ticket.setSeatNumbers(String.join(", ", names));
    }

    private static Ticket map(ResultSet rs) throws SQLException {
        Ticket t = new Ticket(); t.setTicketId(rs.getInt("TicketID")); t.setTicketCode(rs.getString("TicketCode"));
        t.setUserId(rs.getInt("UserID")); t.setShowtimeId(rs.getInt("ShowtimeID")); t.setMovieTitle(rs.getString("MovieTitle"));
        t.setRoomName(rs.getString("RoomName")); t.setStartTime(rs.getTimestamp("StartTime").toLocalDateTime());
        t.setTotalAmount(rs.getBigDecimal("TotalAmount").doubleValue()); t.setStatus(rs.getString("Status"));
        Timestamp expires = rs.getTimestamp("ExpiresAt"), created = rs.getTimestamp("CreatedAt"), confirmed = rs.getTimestamp("ConfirmedAt");
        t.setExpiresAt(expires == null ? null : expires.toLocalDateTime()); t.setCreatedAt(created == null ? null : created.toLocalDateTime());
        t.setPaidAt(confirmed == null ? null : confirmed.toLocalDateTime()); t.setPaymentMethod(rs.getString("PaymentMethod")); return t;
    }

    private static void expireTicket(Connection c, int ticketId) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("UPDATE dbo.TicketDetails SET IsOccupied=0 WHERE TicketID=?")) {
            p.setInt(1, ticketId); p.executeUpdate();
        }
        try (PreparedStatement p = c.prepareStatement(
                "UPDATE dbo.Tickets SET Status='EXPIRED' WHERE TicketID=? AND Status='PENDING'")) { p.setInt(1, ticketId); p.executeUpdate(); }
    }

    private static void rollback(Connection c) {
        try { c.rollback(); } catch (SQLException ignored) { /* preserve the original failure */ }
    }
}
