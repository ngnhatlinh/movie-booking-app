package view.admin;

import model.User;
import view.auth.LoginFrame;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/** Khung quản trị: menu bên trái, nội dung bên phải. Mỗi mục là một màn hình riêng. */
public class AdminFrame extends JFrame {

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = new JPanel();

    public AdminFrame(User admin) {
        super("MovieTicket - Quản trị");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(AppTheme.INK);
        sidebar.setPreferredSize(new Dimension(190, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD, AppTheme.PAD, AppTheme.PAD, AppTheme.PAD));

        add(buildHeader(admin), BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        addPage("Tổng quan", "dashboard", new DashboardPanel());
        addPage("Phim", "movies", new MoviesPanel());
        addPage("Suất chiếu", "showtimes", new ShowtimesPanel());
        addPage("Phòng chiếu", "rooms", new RoomsPanel());
        addPage("Khách hàng", "users", new UsersPanel());
        addPage("Báo cáo", "reports", new ReportsPanel());

        setSize(1100, 700);
        setLocationRelativeTo(null);
    }

    private void addPage(String label, String key, JPanel page) {
        content.add(page, key);

        JButton button = new JButton(label);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBackground(AppTheme.RED);
        button.setForeground(Color.WHITE);
        button.setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(e -> {
            cards.show(content, key);
            if (page instanceof Reloadable r) {
                r.reload();
            }
        });

        sidebar.add(button);
        sidebar.add(javax.swing.Box.createVerticalStrut(6));
    }

    private JPanel buildHeader(User admin) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                BorderFactory.createEmptyBorder(AppTheme.PAD, AppTheme.PAD * 2, AppTheme.PAD, AppTheme.PAD * 2)));

        JLabel title = new JLabel("Quản trị rạp chiếu");
        title.setFont(AppTheme.FONT_SUBTITLE);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JLabel hello = new JLabel("Quản trị viên: " + admin.getFullName());
        hello.setForeground(AppTheme.TEXT_MUTED);
        StyledButton btnLogout = new StyledButton("Đăng xuất", StyledButton.Kind.SECONDARY);
        btnLogout.addActionListener(e -> logout());
        right.add(hello);
        right.add(btnLogout);

        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void logout() {
        new LoginFrame().setVisible(true);
        dispose();
    }
}
