package service;

import model.Movie;
import model.Room;
import model.Seat;
import model.Showtime;
import model.Ticket;
import model.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DỮ LIỆU MẪU TẠM THỜI, chỉ để xem và thử giao diện. Đây KHÔNG phải dữ liệu thật.
 * Khi A và B làm xong DAO và database, xóa lớp này và để service gọi DAO.
 */
public final class SampleData {

    public static final List<User> USERS = new ArrayList<>();
    public static final List<Movie> MOVIES = new ArrayList<>();
    public static final List<Room> ROOMS = new ArrayList<>();
    public static final List<Seat> SEATS = new ArrayList<>();
    public static final List<Showtime> SHOWTIMES = new ArrayList<>();
    public static final List<Ticket> TICKETS = new ArrayList<>();

    private static int sequence = 100;

    static {
        USERS.add(new User(1, "admin", "Admin@123", "Quản trị viên", "0901234567", "ADMIN"));
        USERS.add(new User(2, "khachhang1", "123456", "Nguyễn Văn A", "0987654321", "CUSTOMER"));
        USERS.add(new User(3, "khachhang2", "123456", "Trần Thị B", "0912345678", "CUSTOMER"));

        addMovie(1, "Mai", "Tâm lý, Tình cảm", 131, "Trấn Thành", "Câu chuyện về cuộc đời của Mai.");
        addMovie(2, "Dune: Hành Tinh Cát 2", "Khoa học viễn tưởng, Hành động", 166, "Denis Villeneuve",
                "Hành trình báo thù của Paul Atreides.");
        addMovie(3, "Exhuma: Quật Mộ Trùng Ma", "Kinh dị, Bí ẩn", 134, "Jang Jae-hyun",
                "Những hiện tượng kỳ bí khi di dời ngôi mộ cổ.");

        addRoom(1, "Phòng 01");
        addRoom(2, "Phòng 02");

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        addShowtime(1, 1, tomorrow.atTime(19, 0), 75000);
        addShowtime(2, 1, tomorrow.atTime(22, 0), 85000);
        addShowtime(3, 2, tomorrow.atTime(20, 0), 80000);
        addShowtime(1, 2, tomorrow.plusDays(1).atTime(18, 0), 75000);

        // Vé mẫu: khachhang1 đã thanh toán ghế C2, C3 (seatId 12, 13) phòng 01 ở suất 1
        Ticket sample = new Ticket();
        sample.setTicketId(1);
        sample.setTicketCode("MBK-SAMPLE-0001");
        sample.setUserId(2);
        sample.setShowtimeId(1);
        sample.setMovieTitle("Mai");
        sample.setRoomName("Phòng 01");
        sample.setStartTime(tomorrow.atTime(19, 0));
        sample.setSeatIds(List.of(12, 13));
        sample.setSeatNumbers("C2, C3");
        sample.setTotalAmount(180000);
        sample.setStatus("CONFIRMED");
        sample.setCreatedAt(LocalDateTime.now().minusDays(1));
        TICKETS.add(sample);
    }

    private SampleData() {}

    public static synchronized int nextId() {
        return ++sequence;
    }

    private static void addMovie(int id, String title, String genre, int duration, String director, String description) {
        Movie m = new Movie();
        m.setMovieId(id);
        m.setTitle(title);
        m.setGenre(genre);
        m.setDuration(duration);
        m.setDirector(director);
        m.setDescription(description);
        m.setActive(true);
        MOVIES.add(m);
    }

    private static void addRoom(int id, String name) {
        Room r = new Room();
        r.setRoomId(id);
        r.setRoomName(name);
        r.setActive(true);
        ROOMS.add(r);
        createSeats(id);
        r.setSeatCount(countSeats(id));
    }

    /** Tạo 20 ghế cho phòng: hàng A, B thường; hàng C, D VIP (phụ thu 15.000 đ). */
    public static void createSeats(int roomId) {
        for (String row : new String[]{"A", "B", "C", "D"}) {
            for (int n = 1; n <= 5; n++) {
                boolean vip = row.equals("C") || row.equals("D");
                SEATS.add(new Seat(SEATS.size() + 1, roomId, row + n,
                        vip ? "VIP" : "STANDARD", vip ? 15000 : 0, "FREE"));
            }
        }
    }

    public static int countSeats(int roomId) {
        int count = 0;
        for (Seat s : SEATS) {
            if (s.getRoomId() == roomId) count++;
        }
        return count;
    }

    private static void addShowtime(int movieId, int roomId, LocalDateTime start, double price) {
        Movie movie = findMovie(movieId);
        Room room = findRoom(roomId);
        Showtime s = new Showtime();
        s.setShowtimeId(SHOWTIMES.size() + 1);
        s.setMovieId(movieId);
        s.setMovieTitle(movie.getTitle());
        s.setRoomId(roomId);
        s.setRoomName(room.getRoomName());
        s.setStartTime(start);
        s.setEndTime(start.plusMinutes(movie.getDuration()));
        s.setBasePrice(price);
        s.setActive(true);
        SHOWTIMES.add(s);
    }

    public static Movie findMovie(int id) {
        for (Movie m : MOVIES) if (m.getMovieId() == id) return m;
        throw new IllegalArgumentException("Không có phim " + id);
    }

    public static Room findRoom(int id) {
        for (Room r : ROOMS) if (r.getRoomId() == id) return r;
        throw new IllegalArgumentException("Không có phòng " + id);
    }
}
