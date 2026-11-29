package service;

import model.Seat;
import model.Showtime;
import model.Ticket;
import util.AppException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** STUB: đặt vé, thanh toán, hủy vé trên dữ liệu mẫu. Code thật do nhóm A viết, dùng transaction. */
public class BookingService {

    private static final int HOLD_MINUTES = 10;
    private static final int CANCEL_BEFORE_MINUTES = 120;

    public List<Seat> getSeatMap(int showtimeId) throws AppException {
        Showtime st = showtimeOrThrow(showtimeId);
        Set<Integer> booked = bookedSeatIds(showtimeId);
        List<Seat> result = new ArrayList<>();
        for (Seat s : SampleData.SEATS) {
            if (s.getRoomId() != st.getRoomId()) continue;
            String status = booked.contains(s.getSeatId()) ? "BOOKED" : "FREE";
            result.add(new Seat(s.getSeatId(), s.getRoomId(), s.getSeatNumber(), s.getSeatType(),
                    s.getSurcharge(), status));
        }
        return result;
    }

    /** Giữ ghế: tạo vé PENDING, hết hạn sau HOLD_MINUTES phút. */
    public Ticket holdSeats(int userId, int showtimeId, List<Integer> seatIds) throws AppException {
        Showtime st = showtimeOrThrow(showtimeId);
        if (!st.isActive() || !st.getStartTime().isAfter(LocalDateTime.now())) {
            throw new AppException("Suất chiếu này không còn nhận đặt vé.");
        }
        if (seatIds == null || seatIds.isEmpty()) {
            throw new AppException("Vui lòng chọn ít nhất một ghế.");
        }
        Set<Integer> booked = bookedSeatIds(showtimeId);
        List<String> names = new ArrayList<>();
        double total = 0;
        for (int seatId : seatIds) {
            Seat seat = seatOrThrow(seatId, st.getRoomId());
            if (booked.contains(seatId)) {
                throw new AppException("Ghế " + seat.getSeatNumber() + " vừa được người khác đặt. Vui lòng chọn lại.");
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
        SampleData.TICKETS.add(t);
        return t;
    }

    public List<Ticket> getMyTickets(int userId) throws AppException {
        expireStale();
        LocalDateTime now = LocalDateTime.now();
        List<Ticket> result = new ArrayList<>();
        for (Ticket t : SampleData.TICKETS) {
            if (t.getUserId() != userId) continue;
            t.setCancellable("CONFIRMED".equals(t.getStatus())
                    && t.getStartTime().minusMinutes(CANCEL_BEFORE_MINUTES).isAfter(now));
            result.add(t);
        }
        result.sort(Comparator.comparing(Ticket::getCreatedAt).reversed());
        return result;
    }

    public void payTicket(int ticketId, String method) throws AppException {
        Ticket t = ticketOrThrow(ticketId);
        if (!"PENDING".equals(t.getStatus())) {
            throw new AppException("Vé này không còn ở trạng thái chờ thanh toán.");
        }
        if (t.getExpiresAt() != null && !t.getExpiresAt().isAfter(LocalDateTime.now())) {
            t.setStatus("EXPIRED");
            throw new AppException("Đã hết thời gian giữ ghế. Vui lòng đặt lại.");
        }
        if (!List.of("CASH", "CARD", "EWALLET").contains(method)) {
            throw new AppException("Phương thức thanh toán không hợp lệ.");
        }
        t.setStatus("CONFIRMED");
        t.setExpiresAt(null);
    }

    public void cancelTicket(int ticketId, int userId) throws AppException {
        Ticket t = ticketOrThrow(ticketId);
        if (t.getUserId() != userId) {
            throw new AppException("Bạn không có quyền hủy vé này.");
        }
        if (!"CONFIRMED".equals(t.getStatus())) {
            throw new AppException("Chỉ hủy được vé đã thanh toán.");
        }
        if (!t.getStartTime().minusMinutes(CANCEL_BEFORE_MINUTES).isAfter(LocalDateTime.now())) {
            throw new AppException("Chỉ hủy được vé trước giờ chiếu ít nhất " + (CANCEL_BEFORE_MINUTES / 60) + " giờ.");
        }
        t.setStatus("CANCELLED");
        t.setCancellable(false);
    }

    private static void expireStale() {
        LocalDateTime now = LocalDateTime.now();
        for (Ticket t : SampleData.TICKETS) {
            if ("PENDING".equals(t.getStatus()) && t.getExpiresAt() != null && !t.getExpiresAt().isAfter(now)) {
                t.setStatus("EXPIRED");
            }
        }
    }

    /** Ghế đang bị giữ hoặc đã bán ở một suất chiếu. */
    private static Set<Integer> bookedSeatIds(int showtimeId) {
        expireStale();
        Set<Integer> ids = new HashSet<>();
        for (Ticket t : SampleData.TICKETS) {
            if (t.getShowtimeId() != showtimeId) continue;
            if ("PENDING".equals(t.getStatus()) || "CONFIRMED".equals(t.getStatus())) {
                ids.addAll(t.getSeatIds());
            }
        }
        return ids;
    }

    private static Showtime showtimeOrThrow(int id) throws AppException {
        for (Showtime s : SampleData.SHOWTIMES) if (s.getShowtimeId() == id) return s;
        throw new AppException("Không tìm thấy suất chiếu.");
    }

    private static Ticket ticketOrThrow(int id) throws AppException {
        for (Ticket t : SampleData.TICKETS) if (t.getTicketId() == id) return t;
        throw new AppException("Không tìm thấy vé.");
    }

    private static Seat seatOrThrow(int seatId, int roomId) throws AppException {
        for (Seat s : SampleData.SEATS) {
            if (s.getSeatId() == seatId && s.getRoomId() == roomId) return s;
        }
        throw new AppException("Ghế không thuộc phòng của suất chiếu này.");
    }
}
