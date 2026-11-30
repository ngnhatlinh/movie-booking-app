package service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

    // Lấy sơ đồ ghế theo suất chiếu
    public List<Seat> getSeatMap(int showtimeId) throws AppException {

        Showtime st = showtimeOrThrow(showtimeId);

        Room room = roomOrThrow(st.getRoomId());
        Movie movie = movieOrThrow(st.getMovieId());

        if (!room.isActive() || !movie.isActive() || !st.isActive()) {
            throw new AppException(
                    "Suất chiếu không còn khả dụng.");
        }

        Set<Integer> booked = bookedSeatIds(showtimeId);

        List<Seat> result = new ArrayList<>();

        for (Seat s : SampleData.SEATS) {

            if (s.getRoomId() != st.getRoomId()) {
                continue;
            }

            String status = booked.contains(s.getSeatId())
                    ? "BOOKED"
                    : "FREE";

            result.add(new Seat(
                    s.getSeatId(),
                    s.getRoomId(),
                    s.getSeatNumber(),
                    s.getSeatType(),
                    s.getSurcharge(),
                    status
            ));
        }

        return result;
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

            throw new AppException(
                    "Suất chiếu này không còn nhận đặt vé.");
        }

        if (seatIds == null || seatIds.isEmpty()) {
            throw new AppException(
                    "Vui lòng chọn ít nhất một ghế.");
        }

        Set<Integer> uniqueSeatIds = new HashSet<>(seatIds);

        if (uniqueSeatIds.size() != seatIds.size()) {
            throw new AppException(
                    "Bạn không thể chọn trùng ghế.");
        }

        Set<Integer> booked = bookedSeatIds(showtimeId);

        List<String> names = new ArrayList<>();
        double total = 0;

        for (int seatId : seatIds) {

            Seat seat = seatOrThrow(seatId, st.getRoomId());

            if (booked.contains(seatId)) {
                throw new AppException(
                        "Ghế " + seat.getSeatNumber()
                        + " đã được giữ hoặc đặt. Vui lòng chọn lại.");
            }

            if (!"ACTIVE".equalsIgnoreCase(seat.getStatus())
                    && !"FREE".equalsIgnoreCase(seat.getStatus())) {

                throw new AppException(
                        "Ghế " + seat.getSeatNumber()
                        + " không thể đặt.");
            }

            names.add(seat.getSeatNumber());

            total += st.getBasePrice() + seat.getSurcharge();
        }

        int id = SampleData.nextId();
        LocalDateTime now = LocalDateTime.now();

        Ticket t = new Ticket();

        t.setTicketId(id);
        t.setTicketCode(String.format("MBK-%06d", id));
        t.setUserId(userId);
        t.setShowtimeId(showtimeId);
        t.setMovieTitle(st.getMovieTitle());
        t.setRoomName(st.getRoomName());
        t.setStartTime(st.getStartTime());
        t.setSeatIds(List.copyOf(seatIds));
        t.setSeatNumbers(String.join(", ", names));
        t.setTotalAmount(total);
        t.setStatus("PENDING");
        t.setExpiresAt(now.plusMinutes(HOLD_MINUTES));
        t.setCreatedAt(now);
        t.setPaidAt(null);
        t.setPaymentMethod(null);
        t.setCancellable(false);

        SampleData.TICKETS.add(t);

        return t;
    }

    // Lấy danh sách vé của người dùng
    public List<Ticket> getMyTickets(int userId) throws AppException {

        expireStale();

        LocalDateTime now = LocalDateTime.now();
        List<Ticket> result = new ArrayList<>();

        for (Ticket t : SampleData.TICKETS) {

            if (t.getUserId() != userId) {
                continue;
            }

            t.setCancellable(
                    "CONFIRMED".equals(t.getStatus())
                    && t.getStartTime() != null
                    && t.getStartTime()
                    .minusMinutes(CANCEL_BEFORE_MINUTES)
                    .isAfter(now)
            );

            result.add(t);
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

            t.setStatus("EXPIRED");
            t.setCancellable(false);

            throw new AppException(
                    "Đã hết thời gian giữ ghế. Vui lòng đặt lại.");
        }

        if (method == null
                || !List.of("CASH", "CARD", "EWALLET")
                .contains(method.toUpperCase())) {

            throw new AppException(
                    "Phương thức thanh toán không hợp lệ.");
        }

        LocalDateTime paidTime = LocalDateTime.now();

        t.setStatus("CONFIRMED");
        t.setExpiresAt(null);
        t.setPaidAt(paidTime);
        t.setPaymentMethod(method.toUpperCase());

        t.setCancellable(
                t.getStartTime() != null
                && t.getStartTime()
                .minusMinutes(CANCEL_BEFORE_MINUTES)
                .isAfter(paidTime)
        );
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

        t.setStatus("CANCELLED");
        t.setCancellable(false);
    }

    // Chuyển vé PENDING quá thời hạn sang EXPIRED
    private static void expireStale() {

        LocalDateTime now = LocalDateTime.now();

        for (Ticket t : SampleData.TICKETS) {

            if ("PENDING".equals(t.getStatus())
                    && t.getExpiresAt() != null
                    && !t.getExpiresAt().isAfter(now)) {

                t.setStatus("EXPIRED");
                t.setCancellable(false);
            }
        }
    }

    // Lấy danh sách ghế đang được giữ hoặc đã bán
    private static Set<Integer> bookedSeatIds(int showtimeId) {

        expireStale();

        Set<Integer> ids = new HashSet<>();

        for (Ticket t : SampleData.TICKETS) {

            if (t.getShowtimeId() != showtimeId) {
                continue;
            }

            if ("PENDING".equals(t.getStatus())
                    || "CONFIRMED".equals(t.getStatus())) {

                ids.addAll(t.getSeatIds());
            }
        }

        return ids;
    }

    // Tìm suất chiếu
    private static Showtime showtimeOrThrow(int id) throws AppException {

        for (Showtime s : SampleData.SHOWTIMES) {

            if (s.getShowtimeId() == id) {
                return s;
            }
        }

        throw new AppException(
                "Không tìm thấy suất chiếu.");
    }

    // Tìm phim
    private static Movie movieOrThrow(int id) throws AppException {

        for (Movie m : SampleData.MOVIES) {

            if (m.getMovieId() == id) {
                return m;
            }
        }

        throw new AppException(
                "Không tìm thấy phim.");
    }

    // Tìm phòng
    private static Room roomOrThrow(int id) throws AppException {

        for (Room r : SampleData.ROOMS) {

            if (r.getRoomId() == id) {
                return r;
            }
        }

        throw new AppException(
                "Không tìm thấy phòng chiếu.");
    }

    // Tìm vé
    private static Ticket ticketOrThrow(int id) throws AppException {

        for (Ticket t : SampleData.TICKETS) {

            if (t.getTicketId() == id) {
                return t;
            }
        }

        throw new AppException(
                "Không tìm thấy vé.");
    }

    // Tìm ghế thuộc phòng của suất chiếu
    private static Seat seatOrThrow(int seatId, int roomId)
            throws AppException {

        for (Seat s : SampleData.SEATS) {

            if (s.getSeatId() == seatId
                    && s.getRoomId() == roomId) {

                return s;
            }
        }

        throw new AppException(
                "Ghế không thuộc phòng của suất chiếu này.");
    }
}