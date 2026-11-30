package view.customer;

import model.Movie;
import model.User;
import service.CatalogService;
import util.AppException;
import view.auth.LoginFrame;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/** Khung chính của khách hàng: thanh điều hướng, phim đang chiếu, vé của tôi, hồ sơ. */
public class MainFrame extends JFrame {

    private static final String CARD_BROWSE = "browse";
    private static final String CARD_TICKETS = "tickets";
    private static final int COLUMNS = 4;

    private final User user;
    private final CatalogService catalogService = new CatalogService();
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final MyTicketsPanel ticketsPanel;
    private final JTextField txtSearch = new JTextField(22);
    private final JPanel movieGrid = new JPanel(new GridLayout(0, COLUMNS, 14, 14));
    private final JLabel lblInfo = new JLabel(" ");

    public MainFrame(User user) {
        super("MovieTicket - Đặt vé xem phim");
        this.user = user;
        this.ticketsPanel = new MyTicketsPanel(user.getUserId(), false);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildTopBar(), BorderLayout.NORTH);
        content.add(buildBrowsePanel(), CARD_BROWSE);
        content.add(ticketsPanel, CARD_TICKETS);
        add(content, BorderLayout.CENTER);
        cards.show(content, CARD_BROWSE);

        setSize(1040, 720);
        setLocationRelativeTo(null);
        loadMovies("");
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(AppTheme.PAD, 0));
        bar.setBackground(AppTheme.INK);
        bar.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD, AppTheme.PAD * 2, AppTheme.PAD, AppTheme.PAD * 2));

        JLabel brand = new JLabel("MovieTicket");
        brand.setFont(AppTheme.FONT_TITLE);
        brand.setForeground(Color.WHITE);
        bar.add(brand, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JLabel hello = new JLabel("Xin chào, " + user.getFullName());
        hello.setForeground(Color.WHITE);

        StyledButton btnMovies = new StyledButton("Phim đang chiếu", StyledButton.Kind.SECONDARY);
        StyledButton btnTickets = new StyledButton("Vé của tôi", StyledButton.Kind.SECONDARY);
        StyledButton btnProfile = new StyledButton("Hồ sơ", StyledButton.Kind.SECONDARY);
        StyledButton btnLogout = new StyledButton("Đăng xuất", StyledButton.Kind.SECONDARY);
        btnMovies.addActionListener(e -> cards.show(content, CARD_BROWSE));
        btnTickets.addActionListener(e -> {
            ticketsPanel.reload();
            cards.show(content, CARD_TICKETS);
        });
        btnProfile.addActionListener(e -> new ProfileDialog(this, user).setVisible(true));
        btnLogout.addActionListener(e -> logout());

        right.add(hello);
        right.add(btnMovies);
        right.add(btnTickets);
        right.add(btnProfile);
        right.add(btnLogout);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildBrowsePanel() {
        JPanel wrapper = new JPanel(new BorderLayout(0, AppTheme.PAD));
        wrapper.setBackground(AppTheme.BG);
        wrapper.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        lblInfo.setFont(AppTheme.FONT_SUBTITLE);
        lblInfo.setForeground(AppTheme.TEXT);
        header.add(lblInfo, BorderLayout.WEST);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        search.setOpaque(false);
        StyledButton btnSearch = new StyledButton("Tìm", StyledButton.Kind.SECONDARY);
        btnSearch.addActionListener(e -> loadMovies(txtSearch.getText()));
        txtSearch.addActionListener(e -> loadMovies(txtSearch.getText()));
        search.add(txtSearch);
        search.add(btnSearch);
        header.add(search, BorderLayout.EAST);

        movieGrid.setBackground(AppTheme.BG);
        JPanel gridHolder = new JPanel(new BorderLayout());
        gridHolder.setBackground(AppTheme.BG);
        gridHolder.add(movieGrid, BorderLayout.NORTH);

        wrapper.add(header, BorderLayout.NORTH);
        wrapper.add(new JScrollPane(gridHolder), BorderLayout.CENTER);
        return wrapper;
    }

    private void loadMovies(String keyword) {
        movieGrid.removeAll();
        try {
            List<Movie> movies = catalogService.searchMovies(keyword, false);
            for (Movie movie : movies) {
                movieGrid.add(new MovieCard(movie, this::openMovie));
            }
            lblInfo.setText(movies.isEmpty()
                    ? "Không tìm thấy phim phù hợp."
                    : "Phim đang chiếu (" + movies.size() + ")");
        } catch (AppException ex) {
            lblInfo.setText(ex.getMessage());
        }
        movieGrid.revalidate();
        movieGrid.repaint();
    }

    private void openMovie(Movie movie) {
        new MovieDetailDialog(this, user, movie).setVisible(true);
    }

    private void logout() {
        new LoginFrame().setVisible(true);
        dispose();
    }
}
