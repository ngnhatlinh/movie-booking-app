package view.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import model.Movie;
import service.CatalogService;
import util.AppException;
import view.theme.AppTheme;
import view.theme.StyledButton;

/** Quản lý phim: tìm kiếm, thêm, sửa, ẩn và xóa. */
public class MoviesPanel extends JPanel implements Reloadable {

    private final CatalogService catalogService = new CatalogService();
    private final JTextField txtSearch = new JTextField(20);

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Tên phim", "Thể loại", "Thời lượng (phút)", "Đạo diễn", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(tableModel);
    private List<Movie> movies = new ArrayList<>();

    public MoviesPanel() {
        super(new BorderLayout(0, AppTheme.PAD));

        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(
                AppTheme.PAD * 2,
                AppTheme.PAD * 2,
                AppTheme.PAD * 2,
                AppTheme.PAD * 2));

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));

        add(buildToolbar(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        reload();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        StyledButton btnSearch = new StyledButton("Tìm", StyledButton.Kind.SECONDARY);
        btnSearch.addActionListener(e -> reload());
        txtSearch.addActionListener(e -> reload());

        left.add(txtSearch);
        left.add(btnSearch);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        StyledButton btnAdd = new StyledButton("Thêm phim", StyledButton.Kind.PRIMARY);
        StyledButton btnEdit = new StyledButton("Sửa", StyledButton.Kind.SECONDARY);
        StyledButton btnHide = new StyledButton("Ẩn phim", StyledButton.Kind.SECONDARY);
        StyledButton btnDelete = new StyledButton("Xóa phim", StyledButton.Kind.SECONDARY);

        btnAdd.addActionListener(e -> addMovie());
        btnEdit.addActionListener(e -> editMovie());
        btnHide.addActionListener(e -> hideMovie());
        btnDelete.addActionListener(e -> deleteMovie());

        right.add(btnEdit);
        right.add(btnHide);
        right.add(btnDelete);
        right.add(btnAdd);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);

        return bar;
    }

    @Override
    public void reload() {
        try {
            movies = catalogService.searchMovies(txtSearch.getText(), true);
        } catch (AppException ex) {
            showError(ex.getMessage());
            return;
        }

        tableModel.setRowCount(0);

        for (Movie movie : movies) {
            tableModel.addRow(new Object[]{
                    movie.getMovieId(),
                    movie.getTitle(),
                    movie.getGenre(),
                    movie.getDuration(),
                    movie.getDirector(),
                    movie.isActive() ? "Đang chiếu" : "Đã ẩn"
            });
        }
    }

    private Movie selectedMovie() {
        int row = table.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Vui lòng chọn một phim trong bảng.",
                    "Chú ý",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }

        return movies.get(table.convertRowIndexToModel(row));
    }

    // Thêm phim
    private void addMovie() {
        Movie movie = askMovieForm(null);

        if (movie != null) {
            save(movie, "Đã thêm phim.");
        }
    }

    // Sửa phim
    private void editMovie() {
        Movie selected = selectedMovie();

        if (selected == null) {
            return;
        }

        Movie updated = askMovieForm(selected);

        if (updated != null) {
            save(updated, "Đã cập nhật phim.");
        }
    }

    // Lưu phim
    private void save(Movie movie, String successMessage) {
        try {
            catalogService.saveMovie(movie);
            reload();

            JOptionPane.showMessageDialog(
                    this,
                    successMessage,
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    // Ẩn phim
    private void hideMovie() {
        Movie selected = selectedMovie();

        if (selected == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Ẩn phim \"" + selected.getTitle() + "\" khỏi danh sách khách hàng?\n"
                        + "Lịch sử vé đã bán vẫn được giữ.",
                "Xác nhận",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            catalogService.hideMovie(selected.getMovieId());
            reload();
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    // Xóa phim
    private void deleteMovie() {
        Movie selected = selectedMovie();

        if (selected == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa phim \""
                        + selected.getTitle() + "\"?\n\n"
                        + "Phim sẽ bị xóa khỏi cơ sở dữ liệu.\n"
                        + "Nếu phim đã liên quan đến lịch chiếu hoặc dữ liệu vé, "
                        + "hệ thống sẽ không cho phép xóa.",
                "Xác nhận xóa phim",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            catalogService.deleteMovie(selected.getMovieId());
            reload();

            JOptionPane.showMessageDialog(
                    this,
                    "Đã xóa phim.",
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    /** Form nhập phim dùng chung cho thêm và sửa. Trả về null nếu hủy hoặc nhập sai. */
    private Movie askMovieForm(Movie existing) {

        JTextField txtTitle = new JTextField(
                nz(existing == null ? null : existing.getTitle()), 24);

        JTextField txtGenre = new JTextField(
                nz(existing == null ? null : existing.getGenre()), 24);

        JTextField txtDuration = new JTextField(
                existing == null ? "" : String.valueOf(existing.getDuration()), 24);

        JTextField txtDirector = new JTextField(
                nz(existing == null ? null : existing.getDirector()), 24);

        JTextField txtPoster = new JTextField(
                nz(existing == null ? null : existing.getPosterPath()), 20);

        JButton btnPick = new JButton("Chọn ảnh...");
        btnPick.addActionListener(e -> pickPoster(txtPoster));

        JPanel posterRow = new JPanel(new BorderLayout(6, 0));
        posterRow.add(txtPoster, BorderLayout.CENTER);
        posterRow.add(btnPick, BorderLayout.EAST);

        JTextArea txtDescription = new JTextArea(
                nz(existing == null ? null : existing.getDescription()), 4, 24);

        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Tên phim:"));
        form.add(txtTitle);

        form.add(new JLabel("Thể loại:"));
        form.add(txtGenre);

        form.add(new JLabel("Thời lượng (phút):"));
        form.add(txtDuration);

        form.add(new JLabel("Đạo diễn:"));
        form.add(txtDirector);

        form.add(new JLabel("Poster:"));
        form.add(posterRow);

        form.add(new JLabel("Mô tả:"));
        form.add(new JScrollPane(txtDescription));

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                existing == null ? "Thêm phim" : "Sửa phim",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return null;
        }

        String title = txtTitle.getText().trim();

        if (title.isEmpty()) {
            warn("Tên phim không được để trống.");
            return null;
        }

        int duration;

        try {
            duration = Integer.parseInt(txtDuration.getText().trim());
        } catch (NumberFormatException ex) {
            warn("Thời lượng phải là số nguyên.");
            return null;
        }

        if (duration <= 0) {
            warn("Thời lượng phải lớn hơn 0.");
            return null;
        }

        Movie movie = new Movie();

        if (existing != null) {
            movie.setMovieId(existing.getMovieId());
            movie.setActive(existing.isActive());
        } else {
            movie.setActive(true);
        }

        movie.setTitle(title);
        movie.setGenre(txtGenre.getText().trim());
        movie.setDuration(duration);
        movie.setDirector(txtDirector.getText().trim());
        movie.setPosterPath(txtPoster.getText().trim());
        movie.setDescription(txtDescription.getText().trim());

        return movie;
    }

    // Chọn ảnh poster
    private void pickPoster(JTextField target) {
        JFileChooser chooser = new JFileChooser();

        chooser.setFileFilter(
                new FileNameExtensionFilter("Ảnh (jpg, png)", "jpg", "jpeg", "png"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    // Thông báo cảnh báo
    private void warn(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Chú ý",
                JOptionPane.WARNING_MESSAGE);
    }

    // Thông báo lỗi
    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Lỗi",
                JOptionPane.ERROR_MESSAGE);
    }

    private static String nz(String text) {
        return text == null ? "" : text;
    }
}