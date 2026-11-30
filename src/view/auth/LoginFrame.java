package view.auth;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import model.User;
import service.AuthService;
import util.AppException;
import view.admin.AdminFrame;
import view.customer.MainFrame;
import view.theme.AppTheme;
import view.theme.StyledButton;

/** Màn hình đăng nhập. Admin vào AdminFrame, khách hàng vào MainFrame. */
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final JLabel lblError = new JLabel(" ");
    private final StyledButton btnLogin = new StyledButton("Đăng nhập", StyledButton.Kind.PRIMARY);
    private final StyledButton btnRegister = new StyledButton("Đăng ký", StyledButton.Kind.SECONDARY);

    public LoginFrame() {
        super("MovieTicket - Đăng nhập");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(1, 2));
        add(buildBrandPanel());
        add(buildFormPanel());

        btnLogin.addActionListener(e -> handleLogin());
        btnRegister.addActionListener(e -> new RegisterDialog(this).setVisible(true));
        getRootPane().setDefaultButton(btnLogin);

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private JPanel buildBrandPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(AppTheme.RED);
        panel.setBorder(BorderFactory.createEmptyBorder(60, 36, 60, 36));

        JLabel brand = new JLabel("MovieTicket");
        brand.setFont(AppTheme.FONT_TITLE.deriveFont(30f));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel slogan = new JLabel("<html><body style='width:220px'>Đặt vé xem phim nhanh chóng, chọn ghế trực quan, thanh toán an toàn.</body></html>");
        slogan.setForeground(Color.WHITE);
        slogan.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(brand);
        panel.add(Box.createVerticalStrut(12));
        panel.add(slogan);
        return panel;
    }

    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(AppTheme.BG);

        JPanel card = AppTheme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(340, 340));

        JLabel heading = new JLabel("Đăng nhập");
        heading.setFont(AppTheme.FONT_SUBTITLE);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(16));

        addField(card, "Tên đăng nhập", txtUsername);
        addField(card, "Mật khẩu", txtPassword);

        lblError.setForeground(AppTheme.RED);
        lblError.setFont(AppTheme.FONT_SMALL);
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblError);
        card.add(Box.createVerticalStrut(12));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(AppTheme.CARD);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(btnRegister);
        buttons.add(btnLogin);
        card.add(buttons);

        outer.add(card);
        return outer;
    }

    private static void addField(JPanel card, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(AppTheme.FONT_SMALL);
        lbl.setForeground(AppTheme.TEXT_MUTED);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        card.add(lbl);
        card.add(Box.createVerticalStrut(4));
        card.add(field);
        card.add(Box.createVerticalStrut(12));
    }

    private void handleLogin() {
        System.out.println("BUTTON LOGIN CLICKED");
        String username = txtUsername.getText().trim();
        char[] chars = txtPassword.getPassword();
        String password = new String(chars);
        Arrays.fill(chars, '\0');
        lblError.setText(" ");

        if (username.isEmpty() || password.isEmpty()) {
            lblError.setText("Vui lòng nhập tên đăng nhập và mật khẩu.");
            return;
        }

        try {
            User user = authService.login(username, password);
            if (user == null) {
                lblError.setText("Sai tên đăng nhập hoặc mật khẩu.");
                txtPassword.setText("");
                return;
            }
            if (user.isAdmin()) {
                new AdminFrame(user).setVisible(true);
            } else {
                new MainFrame(user).setVisible(true);
            }
            dispose();
        } catch (AppException ex) {
            lblError.setText(ex.getMessage());
        }
    }
}
