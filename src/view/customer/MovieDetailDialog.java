package view.customer;

import model.Movie;
import model.Showtime;
import model.User;
import service.CatalogService;
import util.AppException;
import util.Formatter;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Chi tiết phim: thông tin, chọn ngày, chọn suất chiếu, mở sơ đồ ghế. */
public class MovieDetailDialog extends JDialog {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int DAYS_AHEAD = 7;

    private final User user;
    private final Movie movie;
    private final CatalogService catalogService = new CatalogService();
    private final List<LocalDate> dates = new ArrayList<>();
    private final JComboBox<String> cbDate = new JComboBox<>();
    private final DefaultListModel<Showtime> showtimeModel = new DefaultListModel<>();
    private final JList<Showtime> showtimeList = new JList<>(showtimeModel);
    private final JLabel lblInfo = new JLabel(" ");
    private final StyledButton btnChoose = new StyledButton("Chọn ghế", StyledButton.Kind.PRIMARY);

    public MovieDetailDialog(Frame owner, User user, Movie movie) {
        super(owner, movie.getTitle(), true);
        this.user = user;
        this.movie = movie;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(AppTheme.PAD * 2, 0));

        add(buildInfoPanel(), BorderLayout.WEST);
        add(buildShowtimePanel(), BorderLayout.CENTER);

        loadDates();
        cbDate.addActionListener(e -> loadShowtimes());
        showtimeList.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                btnChoose.setEnabled(showtimeList.getSelectedIndex() >= 0);
            }
        });
        btnChoose.addActionListener(e -> chooseSeats());
        btnChoose.setEnabled(false);
        loadShowtimes();

        setSize(820, 520);
        setLocationRelativeTo(owner);
    }

    private JPanel buildInfoPanel() {
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(AppTheme.CARD);
        info.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2, 0));
        info.setPreferredSize(new Dimension(300, 0));

        JLabel title = new JLabel(movie.getTitle());
        title.setFont(AppTheme.FONT_SUBTITLE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(title);
        info.add(Box.createVerticalStrut(8));
        info.add(infoLine("Thể loại: " + nz(movie.getGenre())));
        info.add(infoLine("Thời lượng: " + movie.getDuration() + " phút"));
        info.add(infoLine("Đạo diễn: " + nz(movie.getDirector())));
        info.add(Box.createVerticalStrut(10));

        JTextArea description = new JTextArea(nz(movie.getDescription()));
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(AppTheme.FONT_BODY);
        description.setForeground(AppTheme.TEXT_MUTED);
        description.setBackground(AppTheme.CARD);

        JScrollPane scroll = new JScrollPane(description);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(scroll);
        return info;
    }

    private JPanel buildShowtimePanel() {
        JPanel right = new JPanel(new BorderLayout(0, AppTheme.PAD));
        right.setBackground(AppTheme.CARD);
        right.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, 0, AppTheme.PAD * 2, AppTheme.PAD * 2));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setBackground(AppTheme.CARD);
        top.add(new JLabel("Chọn ngày:"));
        top.add(cbDate);

        showtimeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        showtimeList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(TIME_FMT.format(value.getStartTime())
                    + "   •   " + value.getRoomName()
                    + "   •   " + Formatter.money(value.getBasePrice()));
            label.setOpaque(true);
            label.setFont(AppTheme.FONT_BODY);
            label.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            label.setBackground(isSelected ? AppTheme.RED : AppTheme.CARD);
            label.setForeground(isSelected ? Color.WHITE : AppTheme.TEXT);
            return label;
        });

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(AppTheme.CARD);
        lblInfo.setFont(AppTheme.FONT_SMALL);
        lblInfo.setForeground(AppTheme.TEXT_MUTED);
        bottom.add(lblInfo, BorderLayout.CENTER);
        bottom.add(btnChoose, BorderLayout.EAST);

        right.add(top, BorderLayout.NORTH);
        right.add(new JScrollPane(showtimeList), BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);
        return right;
    }

    private void loadDates() {
        LocalDate today = LocalDate.now();
        for (int i = 0; i < DAYS_AHEAD; i++) {
            LocalDate day = today.plusDays(i);
            dates.add(day);
            cbDate.addItem(Formatter.date(day));
        }
    }

    private void loadShowtimes() {
        showtimeModel.clear();
        btnChoose.setEnabled(false);
        int index = cbDate.getSelectedIndex();
        if (index < 0) {
            return;
        }
        try {
            List<Showtime> list = catalogService.getShowtimes(movie.getMovieId(), dates.get(index));
            for (Showtime showtime : list) {
                showtimeModel.addElement(showtime);
            }
            lblInfo.setText(list.isEmpty() ? "Chưa có suất chiếu trong ngày này." : " ");
        } catch (AppException ex) {
            lblInfo.setText(ex.getMessage());
        }
    }

    private void chooseSeats() {
        Showtime selected = showtimeList.getSelectedValue();
        if (selected == null) {
            return;
        }
        new SeatSelectionDialog(this, user, selected).setVisible(true);
    }

    private JLabel infoLine(String text) {
        JLabel label = new JLabel(text);
        label.setFont(AppTheme.FONT_SMALL);
        label.setForeground(AppTheme.TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static String nz(String text) {
        return text == null || text.isBlank() ? "Chưa có thông tin" : text;
    }
}
