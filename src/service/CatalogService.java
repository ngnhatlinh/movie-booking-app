package service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import model.Movie;
import model.Room;
import model.Seat;
import model.Showtime;
import util.AppException;

/** Xử lý phim, phòng chiếu, ghế và suất chiếu. */
public class CatalogService {

    private static final int CLEANUP_MINUTES = 15;

    // Tìm kiếm phim
    public List<Movie> searchMovies(String keyword, boolean includeHidden)
            throws AppException {

        String k = keyword == null
                ? ""
                : keyword.trim().toLowerCase(Locale.ROOT);

        List<Movie> result = new ArrayList<>();

        for (Movie m : SampleData.MOVIES) {
            if (!includeHidden && !m.isActive()) {
                continue;
            }

            if (k.isEmpty()
                    || contains(m.getTitle(), k)
                    || contains(m.getGenre(), k)) {
                result.add(m);
            }
        }

        return result;
    }

    private static boolean contains(String text, String k) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(k);
    }

    // Thêm hoặc cập nhật phim
    public void saveMovie(Movie movie) throws AppException {

        if (movie == null) {
            throw new AppException("Thông tin phim không hợp lệ.");
        }

        if (movie.getTitle() == null
                || movie.getTitle().trim().isEmpty()) {
            throw new AppException("Tên phim không được để trống.");
        }

        if (movie.getDuration() <= 0) {
            throw new AppException("Thời lượng phải lớn hơn 0.");
        }

        movie.setTitle(movie.getTitle().trim());

        if (movie.getMovieId() == 0) {
            movie.setMovieId(SampleData.nextId());
            SampleData.MOVIES.add(movie);
            return;
        }

        Movie existing = SampleData.findMovie(movie.getMovieId());

        existing.setTitle(movie.getTitle());
        existing.setGenre(movie.getGenre());
        existing.setDuration(movie.getDuration());
        existing.setDirector(movie.getDirector());
        existing.setPosterPath(movie.getPosterPath());
        existing.setDescription(movie.getDescription());
    }

    // Ẩn phim
    public void hideMovie(int movieId) throws AppException {
        SampleData.findMovie(movieId).setActive(false);
    }

    // Lấy suất chiếu của phim theo ngày
    public List<Showtime> getShowtimes(int movieId, LocalDate date)
            throws AppException {

        if (date == null) {
            throw new AppException("Vui lòng chọn ngày xem phim.");
        }

        LocalDateTime now = LocalDateTime.now();
        List<Showtime> result = new ArrayList<>();

        for (Showtime s : SampleData.SHOWTIMES) {
            if (s.isActive()
                    && s.getMovieId() == movieId
                    && s.getStartTime() != null
                    && s.getStartTime().toLocalDate().equals(date)
                    && s.getStartTime().isAfter(now)) {

                result.add(s);
            }
        }

        result.sort(Comparator.comparing(Showtime::getStartTime));

        return result;
    }

    // Lấy danh sách phòng
    public List<Room> getRooms(boolean includeHidden) throws AppException {

        List<Room> result = new ArrayList<>();

        for (Room r : SampleData.ROOMS) {
            if (includeHidden || r.isActive()) {
                result.add(r);
            }
        }

        return result;
    }

    // Thêm hoặc cập nhật phòng
    public void saveRoom(Room room) throws AppException {

        if (room == null) {
            throw new AppException("Thông tin phòng không hợp lệ.");
        }

        String name = room.getRoomName() == null
                ? ""
                : room.getRoomName().trim();

        if (name.isEmpty()) {
            throw new AppException("Tên phòng không được để trống.");
        }

        for (Room r : SampleData.ROOMS) {
            if (r.getRoomName() != null
                    && r.getRoomName().equalsIgnoreCase(name)
                    && r.getRoomId() != room.getRoomId()) {

                throw new AppException("Tên phòng đã tồn tại.");
            }
        }

        if (room.getRoomId() == 0) {

            int id = SampleData.nextId();

            Room r = new Room();
            r.setRoomId(id);
            r.setRoomName(name);
            r.setActive(true);

            SampleData.ROOMS.add(r);
            SampleData.createSeats(id);

            r.setSeatCount(SampleData.countSeats(id));

            return;
        }

        Room existing = SampleData.findRoom(room.getRoomId());
        existing.setRoomName(name);
    }

    // Bật hoặc tắt phòng
    public void setRoomActive(int roomId, boolean active)
            throws AppException {

        SampleData.findRoom(roomId).setActive(active);
    }

    // Lấy danh sách ghế của phòng
    public List<Seat> getRoomSeats(int roomId) throws AppException {

        boolean active = SampleData.findRoom(roomId).isActive();

        List<Seat> result = new ArrayList<>();

        for (Seat s : SampleData.SEATS) {
            if (s.getRoomId() == roomId) {

                result.add(new Seat(
                        s.getSeatId(),
                        s.getRoomId(),
                        s.getSeatNumber(),
                        s.getSeatType(),
                        s.getSurcharge(),
                        active ? "FREE" : "INACTIVE"
                ));
            }
        }

        return result;
    }

    // Tìm kiếm suất chiếu theo khoảng ngày, phim và phòng
    public List<Showtime> searchShowtimes(
            LocalDate from, LocalDate to, int movieId, int roomId)
            throws AppException {

        if (from == null || to == null) {
            throw new AppException("Vui lòng chọn khoảng ngày.");
        }

        if (from.isAfter(to)) {
            throw new AppException("Ngày bắt đầu không được sau ngày kết thúc.");
        }

        List<Showtime> result = new ArrayList<>();

        for (Showtime s : SampleData.SHOWTIMES) {

            if (s.getStartTime() == null) {
                continue;
            }

            LocalDate day = s.getStartTime().toLocalDate();

            if (day.isBefore(from) || day.isAfter(to)) {
                continue;
            }

            if (movieId != 0 && s.getMovieId() != movieId) {
                continue;
            }

            if (roomId != 0 && s.getRoomId() != roomId) {
                continue;
            }

            result.add(s);
        }

        result.sort(Comparator.comparing(Showtime::getStartTime));

        return result;
    }

    // Thêm hoặc cập nhật suất chiếu
    public void saveShowtime(Showtime showtime) throws AppException {

        if (showtime == null) {
            throw new AppException("Thông tin suất chiếu không hợp lệ.");
        }

        if (showtime.getStartTime() == null) {
            throw new AppException("Vui lòng chọn giờ chiếu.");
        }

        Movie movie = movieOrThrow(showtime.getMovieId());
        Room room = roomOrThrow(showtime.getRoomId());

        if (!movie.isActive()) {
            throw new AppException("Phim này đã ngừng chiếu.");
        }

        if (!room.isActive()) {
            throw new AppException("Phòng này đang ngừng hoạt động.");
        }

        if (showtime.getBasePrice() <= 0) {
            throw new AppException("Giá vé phải lớn hơn 0.");
        }

        if (!showtime.getStartTime().isAfter(LocalDateTime.now())) {
            throw new AppException("Giờ chiếu phải ở tương lai.");
        }

        LocalDateTime start = showtime.getStartTime();
        LocalDateTime end = start.plusMinutes(movie.getDuration());

        for (Showtime other : SampleData.SHOWTIMES) {

            if (!other.isActive()
                    || other.getStartTime() == null
                    || other.getEndTime() == null
                    || other.getRoomId() != room.getRoomId()
                    || other.getShowtimeId() == showtime.getShowtimeId()) {

                continue;
            }

            boolean overlap =
                    start.isBefore(other.getEndTime().plusMinutes(CLEANUP_MINUTES))
                    && end.plusMinutes(CLEANUP_MINUTES).isAfter(other.getStartTime());

            if (overlap) {
                throw new AppException(
                        "Phòng " + room.getRoomName()
                        + " đã có suất chiếu trùng giờ (cần cách nhau "
                        + CLEANUP_MINUTES
                        + " phút để dọn phòng)."
                );
            }
        }

        if (showtime.getShowtimeId() == 0) {

            Showtime s = new Showtime();
            s.setShowtimeId(SampleData.nextId());

            fill(s, showtime, movie, room, end);

            SampleData.SHOWTIMES.add(s);

            showtime.setShowtimeId(s.getShowtimeId());

        } else {

            Showtime s = showtimeOrThrow(showtime.getShowtimeId());

            fill(s, showtime, movie, room, end);
        }
    }

    // Bật hoặc tắt suất chiếu
    public void setShowtimeActive(int showtimeId, boolean active)
            throws AppException {

        showtimeOrThrow(showtimeId).setActive(active);
    }

    // Gán thông tin suất chiếu
    private static void fill(
            Showtime target, Showtime input,
            Movie movie, Room room, LocalDateTime end) {

        target.setMovieId(movie.getMovieId());
        target.setMovieTitle(movie.getTitle());

        target.setRoomId(room.getRoomId());
        target.setRoomName(room.getRoomName());

        target.setStartTime(input.getStartTime());
        target.setEndTime(end);

        target.setBasePrice(input.getBasePrice());
    }

    // Tìm phim
    private static Movie movieOrThrow(int id) throws AppException {

        for (Movie m : SampleData.MOVIES) {
            if (m.getMovieId() == id) {
                return m;
            }
        }

        throw new AppException("Vui lòng chọn phim.");
    }

    // Tìm phòng
    private static Room roomOrThrow(int id) throws AppException {

        for (Room r : SampleData.ROOMS) {
            if (r.getRoomId() == id) {
                return r;
            }
        }

        throw new AppException("Vui lòng chọn phòng.");
    }

    // Tìm suất chiếu
    private static Showtime showtimeOrThrow(int id) throws AppException {

        for (Showtime s : SampleData.SHOWTIMES) {
            if (s.getShowtimeId() == id) {
                return s;
            }
        }

        throw new AppException("Không tìm thấy suất chiếu.");
    }
}