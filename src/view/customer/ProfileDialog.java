package view.customer;

import model.User;
import service.AuthService;
import util.AppException;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.Arrays;

/** Hồ sơ cá nhân: sửa họ tên, số điện thoại và đổi mật khẩu. */
public class ProfileDialog extends JDialog {

    private final AuthService authService = new AuthService();
    private final User user;
    private final JTextField txtFullName = new JTextField(20);
    private final JTextField txtPhone = new JTextField(20);
    private final JPasswordField txtOld = new JPasswordField(20);
    private final JPasswordField txtNew = new JPasswordField(20);
    private final JPasswordField txtConfirm = new JPasswordField(20);

    public ProfileDialog(Frame owner, User user) {
        super(owner, "Hồ sơ cá nhân", true);
        this.user = user;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        txtFullName.setText(user.getFullName());
        txtPhone.setText(user.getPhone() == null ? "" : user.getPhone());

        JPanel body = new JPanel(new GridLayout(2, 1, 0, AppTheme.PAD * 2));
        body.setBackground(AppTheme.BG);
        body.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD, AppTheme.PAD * 2));
        body.add(buildInfoCard());
        body.add(buildPasswordCard());
        add(body, BorderLayout.CENTER);

        setSize(460, 560);
        setLocationRelativeTo(owner);
    }

    private JPanel buildInfoCard() {
        JPanel card = AppTheme.card();
        card.setLayout(new BorderLayout(0, AppTheme.PAD));
        JLabel title = new JLabel("Thông tin cá nhân");
        title.setFont(AppTheme.FONT_SUBTITLE);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBackground(AppTheme.CARD);
        form.add(new JLabel("Tên đăng nhập"));
        form.add(new JLabel(user.getUsername()));
        form.add(new JLabel("Họ tên"));
        form.add(txtFullName);
        form.add(new JLabel("Số điện thoại"));
        form.add(txtPhone);

        StyledButton btnSave = new StyledButton("Lưu thông tin", StyledButton.Kind.PRIMARY);
        btnSave.addActionListener(e -> saveProfile());
        card.add(title, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(rightAligned(btnSave), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPasswordCard() {
        JPanel card = AppTheme.card();
        card.setLayout(new BorderLayout(0, AppTheme.PAD));
        JLabel title = new JLabel("Đổi mật khẩu");
        title.setFont(AppTheme.FONT_SUBTITLE);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBackground(AppTheme.CARD);
        form.add(new JLabel("Mật khẩu hiện tại"));
        form.add(txtOld);
        form.add(new JLabel("Mật khẩu mới"));
        form.add(txtNew);
        form.add(new JLabel("Nhập lại mật khẩu mới"));
        form.add(txtConfirm);

        StyledButton btnChange = new StyledButton("Đổi mật khẩu", StyledButton.Kind.PRIMARY);
        btnChange.addActionListener(e -> changePassword());
        card.add(title, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(rightAligned(btnChange), BorderLayout.SOUTH);
        return card;
    }

    private static JPanel rightAligned(JComponent button) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panel.setBackground(AppTheme.CARD);
        panel.add(button);
        return panel;
    }

    private void saveProfile() {
        try {
            User updated = authService.updateProfile(user.getUserId(), txtFullName.getText().trim(), txtPhone.getText().trim());
            user.setFullName(updated.getFullName());
            user.setPhone(updated.getPhone());
            JOptionPane.showMessageDialog(this, "Đã lưu thông tin.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Chưa thể lưu", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void changePassword() {
        try {
            authService.changePassword(user.getUserId(), readPassword(txtOld), readPassword(txtNew), readPassword(txtConfirm));
            JOptionPane.showMessageDialog(this, "Đã đổi mật khẩu.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            txtOld.setText("");
            txtNew.setText("");
            txtConfirm.setText("");
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Chưa thể đổi mật khẩu", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static String readPassword(JPasswordField field) {
        char[] chars = field.getPassword();
        String value = new String(chars);
        Arrays.fill(chars, '\0');
        return value;
    }
}
