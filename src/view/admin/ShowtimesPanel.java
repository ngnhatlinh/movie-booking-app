package view.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import model.Movie;
import model.Room;
import model.Showtime;
import service.CatalogService;
import util.AppException;
import util.Formatter;
import view.theme.AppTheme;
import view.theme.StyledButton;

public class ShowtimesPanel extends JPanel implements Reloadable {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CatalogService catalogService = new CatalogService();
    private final JTextField txtFrom = new JTextField(10);
    private final JTextField txtTo = new JTextField(10);
    private final JComboBox<Option<Movie>> cbMovie = new JComboBox<>();
    private final JComboBox<Option<Room>> cbRoom = new JComboBox<>();

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Phim", "Phòng", "Bắt đầu", "Kết thúc", "Giá vé", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);
    private List<Showtime> showtimes = List.of();

    public ShowtimesPanel() {
        super(new BorderLayout(0, AppTheme.PAD));

        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(
                AppTheme.PAD * 2,
                AppTheme.PAD * 2,
                AppTheme.PAD * 2,
                AppTheme.PAD * 2));

        txtFrom.setText(LocalDate.now().format(DATE));
        txtTo.setText(LocalDate.now().plusDays(30).format(DATE));

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));

        StyledButton btnSearch = new StyledButton("Tìm", StyledButton.Kind.SECONDARY);
        StyledButton btnAdd = new StyledButton("Thêm suất chiếu", StyledButton.Kind.PRIMARY);
        StyledButton btnEdit = new StyledButton("Sửa", StyledButton.Kind.SECONDARY);
        StyledButton btnHide = new StyledButton("Ẩn suất chiếu", StyledButton.Kind.SECONDARY);
        StyledButton btnDelete = new StyledButton("Xóa suất chiếu", StyledButton.Kind.SECONDARY);

        btnSearch.addActionListener(e -> reload());
        btnAdd.addActionListener(e -> addShowtime());
        btnEdit.addActionListener(e -> editShowtime());
        btnHide.addActionListener(e -> hideShowtime());
        btnDelete.addActionListener(e -> deleteShowtime());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setOpaque(false);

        filters.add(new JLabel("Từ ngày"));
        filters.add(txtFrom);
        filters.add(new JLabel("đến"));
        filters.add(txtTo);
        filters.add(new JLabel("Phim"));
        filters.add(cbMovie);
        filters.add(new JLabel("Phòng"));
        filters.add(cbRoom);
        filters.add(btnSearch);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnDelete);
        actions.add(btnHide);
        actions.add(btnEdit);
        actions.add(btnAdd);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(filters, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.SOUTH);

        add(bar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        reload();
    }

    @Override
    public void reload() {
        LocalDate from;
        LocalDate to;

        try {
            from = LocalDate.parse(txtFrom.getText().trim(), DATE);
            to = LocalDate.parse(txtTo.getText().trim(), DATE);
        } catch (DateTimeParseException ex) {
            warn("Ngày không đúng định dạng dd/MM/yyyy.");
            return;
        }

        if (to.isBefore(from)) {
            warn("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
            return;
        }

        // Lưu lựa chọn hiện tại trước khi làm mới bộ lọc
        Option<Movie> oldMovie = selectedOption(cbMovie);
        Option<Room> oldRoom = selectedOption(cbRoom);

        int selectedMovieId = oldMovie == null || oldMovie.getValue() == null
                ? 0 : oldMovie.getValue().getMovieId();

        int selectedRoomId = oldRoom == null || oldRoom.getValue() == null
                ? 0 : oldRoom.getValue().getRoomId();

        try {
            fillFilterCombos();

            // Khôi phục lựa chọn phim và phòng sau khi làm mới
            if (selectedMovieId != 0) {
                selectByValue(cbMovie, selectedMovieId, m -> m.getMovieId());
            }

            if (selectedRoomId != 0) {
                selectByValue(cbRoom, selectedRoomId, r -> r.getRoomId());
            }

            Option<Movie> movieOption = selectedOption(cbMovie);
            Option<Room> roomOption = selectedOption(cbRoom);

            int movieId = movieOption == null || movieOption.getValue() == null
                    ? 0 : movieOption.getValue().getMovieId();

            int roomId = roomOption == null || roomOption.getValue() == null
                    ? 0 : roomOption.getValue().getRoomId();

            showtimes = catalogService.searchShowtimes(from, to, movieId, roomId);

            model.setRowCount(0);

            for (Showtime s : showtimes) {
                model.addRow(new Object[]{
                        s.getShowtimeId(),
                        s.getMovieTitle(),
                        s.getRoomName(),
                        Formatter.dateTime(s.getStartTime()),
                        Formatter.dateTime(s.getEndTime()),
                        Formatter.money(s.getBasePrice()),
                        s.isActive() ? "Đang mở" : "Đã ẩn"
                });
            }

        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    private void fillFilterCombos() throws AppException {
        cbMovie.removeAllItems();
        cbMovie.addItem(new Option<>("Tất cả phim", null));

        for (Movie m : catalogService.searchMovies("", false)) {
            cbMovie.addItem(new Option<>(m.getTitle(), m));
        }

        cbRoom.removeAllItems();
        cbRoom.addItem(new Option<>("Tất cả phòng", null));

        for (Room r : catalogService.getRooms(false)) {
            cbRoom.addItem(new Option<>(r.getRoomName(), r));
        }
    }

    private static <T> Option<T> selectedOption(JComboBox<Option<T>> combo) {
        return (Option<T>) combo.getSelectedItem();
    }

    private Showtime selected() {
        int row = table.getSelectedRow();

        if (row < 0) {
            return null;
        }

        return showtimes.get(table.convertRowIndexToModel(row));
    }

    private void addShowtime() {
        showForm(null);
    }

    private void editShowtime() {
        Showtime s = selected();

        if (s == null) {
            warn("Vui lòng chọn một suất chiếu trong bảng.");
            return;
        }

        showForm(s);
    }

    private void showForm(Showtime existing) {
        JComboBox<Option<Movie>> fMovie = new JComboBox<>();
        JComboBox<Option<Room>> fRoom = new JComboBox<>();

        try {
            for (Movie m : catalogService.searchMovies("", false)) {
                fMovie.addItem(new Option<>(m.getTitle(), m));
            }

            for (Room r : catalogService.getRooms(false)) {
                fRoom.addItem(new Option<>(r.getRoomName(), r));
            }

        } catch (AppException ex) {
            error(ex.getMessage());
            return;
        }

        if (existing != null) {
            selectByValue(fMovie, existing.getMovieId(), m -> m.getMovieId());
            selectByValue(fRoom, existing.getRoomId(), r -> r.getRoomId());
        }

        JTextField txtStart = new JTextField(
                existing == null
                        ? LocalDate.now().plusDays(1).atTime(19, 0).format(DATE_TIME)
                        : existing.getStartTime().format(DATE_TIME),
                14);

        JTextField txtPrice = new JTextField(
                existing == null
                        ? "75000"
                        : String.valueOf((long) existing.getBasePrice()),
                10);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Phim"));
        form.add(fMovie);
        form.add(new JLabel("Phòng"));
        form.add(fRoom);
        form.add(new JLabel("Giờ chiếu (dd/MM/yyyy HH:mm)"));
        form.add(txtStart);
        form.add(new JLabel("Giá vé cơ bản (đ)"));
        form.add(txtPrice);

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                existing == null ? "Thêm suất chiếu" : "Sửa suất chiếu",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Option<Movie> movieOption = selectedOption(fMovie);
        Option<Room> roomOption = selectedOption(fRoom);

        if (movieOption == null || roomOption == null) {
            warn("Vui lòng chọn phim và phòng.");
            return;
        }

        LocalDateTime start;

        try {
            start = LocalDateTime.parse(txtStart.getText().trim(), DATE_TIME);
        } catch (DateTimeParseException ex) {
            warn("Giờ chiếu không đúng định dạng dd/MM/yyyy HH:mm.");
            return;
        }

        double price;

        try {
            price = Double.parseDouble(txtPrice.getText().trim());
        } catch (NumberFormatException ex) {
            warn("Giá vé phải là số.");
            return;
        }

        Showtime input = new Showtime();

        input.setShowtimeId(existing == null ? 0 : existing.getShowtimeId());
        input.setMovieId(movieOption.getValue().getMovieId());
        input.setRoomId(roomOption.getValue().getRoomId());
        input.setStartTime(start);
        input.setBasePrice(price);

        try {
            catalogService.saveShowtime(input);
            reload();

            JOptionPane.showMessageDialog(
                    this,
                    existing == null ? "Đã thêm suất chiếu." : "Đã cập nhật suất chiếu.",
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (AppException ex) {
            warn(ex.getMessage());
        }
    }

    private void hideShowtime() {
        Showtime s = selected();

        if (s == null) {
            warn("Vui lòng chọn một suất chiếu trong bảng.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Ẩn suất chiếu " + s.getMovieTitle()
                        + " lúc " + Formatter.dateTime(s.getStartTime()) + "?\n"
                        + "Các vé đã bán cho suất này vẫn được giữ.",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            catalogService.setShowtimeActive(s.getShowtimeId(), false);
            reload();
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    // Xóa cứng suất chiếu
    private void deleteShowtime() {
        Showtime s = selected();

        if (s == null) {
            warn("Vui lòng chọn một suất chiếu trong bảng.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa suất chiếu này?\n\n"
                        + "Phim: " + s.getMovieTitle() + "\n"
                        + "Phòng: " + s.getRoomName() + "\n"
                        + "Bắt đầu: " + Formatter.dateTime(s.getStartTime()) + "\n\n"
                        + "Suất chiếu sẽ bị xóa hoàn toàn khỏi hệ thống.\n"
                        + "Nếu suất chiếu đã có dữ liệu vé, hệ thống sẽ không cho xóa.",
                "Xác nhận xóa suất chiếu",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            catalogService.deleteShowtime(s.getShowtimeId());

            JOptionPane.showMessageDialog(
                    this,
                    "Đã xóa suất chiếu.",
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);

            reload();

        } catch (AppException ex) {
            error(ex.getMessage());
            reload();
        }
    }

    private static <T> void selectByValue(
            JComboBox<Option<T>> combo,
            int id,
            java.util.function.ToIntFunction<T> idOf) {

        for (int i = 0; i < combo.getItemCount(); i++) {
            Option<T> o = combo.getItemAt(i);

            if (o.getValue() != null && idOf.applyAsInt(o.getValue()) == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Chú ý",
                JOptionPane.WARNING_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Lỗi",
                JOptionPane.ERROR_MESSAGE);
    }
}