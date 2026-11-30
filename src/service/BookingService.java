package service;

import dao.MovieDAO;
import dao.RoomDAO;
import dao.SeatDAO;
import dao.ShowtimeDAO;
import dao.TicketDAO;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import model.Movie;
import model.Room;
import model.Seat;
import model.Showtime;
import model.Ticket;
import util.AppException;

/** Xử lý giữ ghế, đặt vé, thanh toán và hủy vé. */
public class BookingService {

    private static final int HOLD_MINUTES = 10;
    private static final int CANCEL_BEFORE_MINUTES = 120;

    private final TicketDAO ticketDAO = new TicketDAO();
    private final SeatDAO seatDAO = new SeatDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final MovieDAO movieDAO = new MovieDAO();
    private final RoomDAO roomDAO = new RoomDAO();

    // Lấy sơ đồ ghế theo suất chiếu
    public List<Seat> getSeatMap(int showtimeId) throws AppException {

        Showtime st = showtimeOrThrow(showtimeId);

        Room room = roomOrThrow(st.getRoomId());
        Movie movie = movieOrThrow(st.getMovieId());

        if (!room.isActive() || !movie.isActive() || !st.isActive()) {
            throw new AppException("Suất chiếu không còn khả dụng.");
        }

        return seatDAO.findByShowtime(showtimeId);
    }

    // Giữ ghế và tạo vé chờ thanh toán
    public Ticket holdSeats(int userId, int showtimeId, List<Integer> seatIds)
            throws AppException {

        expireStale();

        Showtime st = showtimeOrThrow(showtimeId);

        Room room = roomOrThrow(st.getRoomId());
        Movie movie = movieOrThrow(st.getMovieId());

        if (!st.isActive()
                || !room.isActive()
                || !movie.isActive()
                || st.getStartTime() == null
                || !st.getStartTime().isAfter(LocalDateTime.now())) {

            throw new AppException("Suất chiếu này không còn nhận đặt vé.");
        }

        if (seatIds == null || seatIds.isEmpty()) {
            throw new AppException("Vui lòng chọn ít nhất một ghế.");
        }

        if (seatIds.stream().distinct().count() != seatIds.size()) {
            throw new AppException("Bạn không thể chọn trùng ghế.");
        }

        List<Seat> seats = seatDAO.findByShowtime(showtimeId);

        for (int seatId : seatIds) {

            Seat seat = null;

            for (Seat s : seats) {
                if (s.getSeatId() == seatId) {
                    seat = s;
                    break;
                }
            }

            if (seat == null) {
                throw new AppException(
                        "Ghế không thuộc phòng của suất chiếu này.");
            }

            if ("BOOKED".equalsIgnoreCase(seat.getStatus())) {
                throw new AppException(
                        "Ghế " + seat.getSeatNumber()
                        + " đã được giữ hoặc đặt. Vui lòng chọn lại.");
            }

            if (!"FREE".equalsIgnoreCase(seat.getStatus())
                    && !"ACTIVE".equalsIgnoreCase(seat.getStatus())) {

                throw new AppException(
                        "Ghế " + seat.getSeatNumber()
                        + " không thể đặt.");
            }
        }

        return ticketDAO.holdSeats(
                userId,
                showtimeId,
                seatIds,
                HOLD_MINUTES
        );
    }

    // Lấy danh sách vé của người dùng
    public List<Ticket> getMyTickets(int userId) throws AppException {

        expireStale();

        LocalDateTime now = LocalDateTime.now();

        List<Ticket> result = ticketDAO.findByUser(userId);

        for (Ticket t : result) {

            t.setCancellable(
                    "CONFIRMED".equals(t.getStatus())
                    && t.getStartTime() != null
                    && t.getStartTime()
                    .minusMinutes(CANCEL_BEFORE_MINUTES)
                    .isAfter(now)
            );
        }

        result.sort(
                Comparator.comparing(
                        Ticket::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        return result;
    }

    // Thanh toán vé
    public void payTicket(int ticketId, String method) throws AppException {

        expireStale();

        Ticket t = ticketOrThrow(ticketId);

        if (!"PENDING".equals(t.getStatus())) {
            throw new AppException(
                    "Vé này không còn ở trạng thái chờ thanh toán.");
        }

        if (t.getExpiresAt() == null
                || !t.getExpiresAt().isAfter(LocalDateTime.now())) {

            throw new AppException(
                    "Đã hết thời gian giữ ghế. Vui lòng đặt lại.");
        }

        if (method == null
                || !List.of("CASH", "CARD", "EWALLET")
                .contains(method.toUpperCase())) {

            throw new AppException(
                    "Phương thức thanh toán không hợp lệ.");
        }

        ticketDAO.confirmPayment(ticketId, method.toUpperCase());
    }

    // Hủy vé đã thanh toán
    public void cancelTicket(int ticketId, int userId) throws AppException {

        Ticket t = ticketOrThrow(ticketId);

        if (t.getUserId() != userId) {
            throw new AppException(
                    "Bạn không có quyền hủy vé này.");
        }

        if (!"CONFIRMED".equals(t.getStatus())) {
            throw new AppException(
                    "Chỉ hủy được vé đã thanh toán.");
        }

        if (t.getStartTime() == null
                || !t.getStartTime()
                .minusMinutes(CANCEL_BEFORE_MINUTES)
                .isAfter(LocalDateTime.now())) {

            throw new AppException(
                    "Chỉ hủy được vé trước giờ chiếu ít nhất "
                    + (CANCEL_BEFORE_MINUTES / 60) + " giờ.");
        }

        ticketDAO.cancel(
                ticketId,
                userId,
                CANCEL_BEFORE_MINUTES
        );
    }

    // Chuyển vé PENDING quá thời hạn sang EXPIRED
    private void expireStale() {
        ticketDAO.expirePending();
    }

    // Tìm suất chiếu
    private Showtime showtimeOrThrow(int id) throws AppException {

        Showtime s = showtimeDAO.findById(id);

        if (s == null) {
            throw new AppException("Không tìm thấy suất chiếu.");
        }

        return s;
    }

    // Tìm phim
    private Movie movieOrThrow(int id) throws AppException {

        Movie m = movieDAO.findById(id);

        if (m == null) {
            throw new AppException("Không tìm thấy phim.");
        }

        return m;
    }

    // Tìm phòng
    private Room roomOrThrow(int id) throws AppException {

        Room r = roomDAO.findById(id);

        if (r == null) {
            throw new AppException("Không tìm thấy phòng chiếu.");
        }

        return r;
    }

    // Tìm vé
    private Ticket ticketOrThrow(int id) throws AppException {

        Ticket t = ticketDAO.findById(id);

        if (t == null) {
            throw new AppException("Không tìm thấy vé.");
        }

        return t;
    }
}