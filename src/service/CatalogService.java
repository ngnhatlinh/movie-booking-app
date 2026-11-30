package service;

import dao.DatabaseException;
import dao.MovieDAO;
import dao.RoomDAO;
import dao.SeatDAO;
import dao.ShowtimeDAO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import model.Movie;
import model.Room;
import model.Seat;
import model.Showtime;
import util.AppException;

/** Xử lý phim, phòng chiếu, ghế và suất chiếu. */
public class CatalogService {

    private static final int CLEANUP_MINUTES = 15;

    private final MovieDAO movieDAO = new MovieDAO();
    private final RoomDAO roomDAO = new RoomDAO();
    private final SeatDAO seatDAO = new SeatDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();

    // Tìm kiếm phim
    public List<Movie> searchMovies(String keyword, boolean includeHidden)
            throws AppException {

        return movieDAO.search(keyword, includeHidden);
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
            movieDAO.insert(movie);
        } else {
            movieDAO.update(movie);
        }
    }

    // Ẩn phim
    public void hideMovie(int movieId) throws AppException {

        if (movieDAO.findById(movieId) == null) {
            throw new AppException("Không tìm thấy phim.");
        }

        movieDAO.setActive(movieId, false);
    }

    // Xóa phim
    public void deleteMovie(int movieId) throws AppException {

        if (movieDAO.findById(movieId) == null) {
            throw new AppException("Không tìm thấy phim.");
        }

        try {
            if (!movieDAO.delete(movieId)) {
                throw new AppException("Không thể xóa phim.");
            }
        } catch (DatabaseException ex) {
            throw new AppException(
                    "Không thể xóa phim này vì phim đang liên quan "
                    + "đến lịch chiếu hoặc dữ liệu vé.");
        }
    }

    // Lấy suất chiếu của phim theo ngày
    public List<Showtime> getShowtimes(int movieId, LocalDate date)
            throws AppException {

        if (date == null) {
            throw new AppException("Vui lòng chọn ngày xem phim.");
        }

        List<Showtime> result =
                showtimeDAO.findForMovieOnDate(movieId, date);

        LocalDateTime now = LocalDateTime.now();

        result.removeIf(s ->
                !s.isActive()
                || s.getStartTime() == null
                || !s.getStartTime().isAfter(now)
        );

        result.sort(Comparator.comparing(Showtime::getStartTime));

        return result;
    }

    // Lấy danh sách phòng
    public List<Room> getRooms(boolean includeHidden) throws AppException {

        return roomDAO.findAll(includeHidden);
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

        for (Room r : roomDAO.findAll(true)) {

            if (r.getRoomName() != null
                    && r.getRoomName().equalsIgnoreCase(name)
                    && r.getRoomId() != room.getRoomId()) {

                throw new AppException("Tên phòng đã tồn tại.");
            }
        }

        room.setRoomName(name);

        roomDAO.save(room);
    }

    // Xóa phòng chiếu
    public void deleteRoom(int roomId) throws AppException {

        if (roomDAO.findById(roomId) == null) {
            throw new AppException("Không tìm thấy phòng chiếu.");
        }

        try {
            if (!roomDAO.delete(roomId)) {
                throw new AppException("Không thể xóa phòng chiếu.");
            }
        } catch (DatabaseException ex) {
            throw new AppException(
                    "Không thể xóa phòng này vì đang liên quan "
                    + "đến suất chiếu hoặc dữ liệu vé.");
        }
    }

    // Bật hoặc tắt phòng
    public void setRoomActive(int roomId, boolean active)
            throws AppException {

        if (roomDAO.findById(roomId) == null) {
            throw new AppException("Không tìm thấy phòng chiếu.");
        }

        roomDAO.setActive(roomId, active);
    }

    // Lấy danh sách ghế của phòng
    public List<Seat> getRoomSeats(int roomId) throws AppException {

        roomOrThrow(roomId);

        return seatDAO.findByRoom(roomId);
    }

    // Tìm kiếm suất chiếu theo khoảng ngày, phim và phòng
    public List<Showtime> searchShowtimes(
            LocalDate from, LocalDate to, int movieId, int roomId)
            throws AppException {

        if (from == null || to == null) {
            throw new AppException("Vui lòng chọn khoảng ngày.");
        }

        if (from.isAfter(to)) {
            throw new AppException(
                    "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        List<Showtime> result =
                showtimeDAO.search(from, to, movieId, roomId);

        result.sort(Comparator.comparing(
                Showtime::getStartTime,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        return result;
    }

    // Thêm hoặc cập nhật suất chiếu
    public void saveShowtime(Showtime showtime) throws AppException {

        if (showtime == null) {
            throw new AppException(
                    "Thông tin suất chiếu không hợp lệ.");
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

        LocalDateTime end =
                showtime.getStartTime().plusMinutes(movie.getDuration());

        showtime.setMovieTitle(movie.getTitle());
        showtime.setRoomName(room.getRoomName());
        showtime.setEndTime(end);

        showtimeDAO.save(showtime, CLEANUP_MINUTES);
    }

    // Xóa suất chiếu
    public void deleteShowtime(int showtimeId) throws AppException {

        if (showtimeDAO.findById(showtimeId) == null) {
            throw new AppException("Không tìm thấy suất chiếu.");
        }

        try {
            if (!showtimeDAO.delete(showtimeId)) {
                throw new AppException("Không thể xóa suất chiếu.");
            }
        } catch (DatabaseException ex) {
            throw new AppException(
                    "Không thể xóa suất chiếu này vì đã có dữ liệu vé "
                    + "hoặc dữ liệu liên quan.");
        }
    }

    // Bật hoặc tắt suất chiếu
    public void setShowtimeActive(int showtimeId, boolean active)
            throws AppException {

        if (showtimeDAO.findById(showtimeId) == null) {
            throw new AppException("Không tìm thấy suất chiếu.");
        }

        showtimeDAO.setActive(showtimeId, active);
    }

    // Tìm phim
    private Movie movieOrThrow(int id) throws AppException {

        Movie m = movieDAO.findById(id);

        if (m == null) {
            throw new AppException("Vui lòng chọn phim.");
        }

        return m;
    }

    // Tìm phòng
    private Room roomOrThrow(int id) throws AppException {

        Room r = roomDAO.findById(id);

        if (r == null) {
            throw new AppException("Vui lòng chọn phòng.");
        }

        return r;
    }

    // Tìm suất chiếu
    private Showtime showtimeOrThrow(int id) throws AppException {

        Showtime s = showtimeDAO.findById(id);

        if (s == null) {
            throw new AppException("Không tìm thấy suất chiếu.");
        }

        return s;
    }
}