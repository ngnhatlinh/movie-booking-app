package view.auth;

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
import java.awt.Component;
import java.awt.Frame;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;

/** Form đăng ký tài khoản khách hàng. Mọi kiểm tra nghiệp vụ nằm trong AuthService. */
public class RegisterDialog extends JDialog {

    private final AuthService authService = new AuthService();
    private final JTextField txtUsername = new JTextField(22);
    private final JTextField txtFullName = new JTextField(22);
    private final JTextField txtPhone = new JTextField(22);
    private final JPasswordField txtPassword = new JPasswordField(22);
    private final JPasswordField txtConfirm = new JPasswordField(22);

    public RegisterDialog(Frame owner) {
        super(owner, "Đăng ký tài khoản", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBackground(AppTheme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD, AppTheme.PAD * 2));
        addRow(form, "Tên đăng nhập", txtUsername);
        addRow(form, "Họ tên", txtFullName);
        addRow(form, "Số điện thoại", txtPhone);
        addRow(form, "Mật khẩu", txtPassword);
        addRow(form, "Nhập lại mật khẩu", txtConfirm);

        StyledButton btnCancel = new StyledButton("Hủy", StyledButton.Kind.SECONDARY);
        StyledButton btnRegister = new StyledButton("Đăng ký", StyledButton.Kind.PRIMARY);
        btnCancel.addActionListener(e -> dispose());
        btnRegister.addActionListener(e -> handleRegister());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(AppTheme.CARD);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));
        buttons.add(btnCancel);
        buttons.add(btnRegister);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnRegister);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private static void addRow(JPanel form, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(lbl);
        form.add(field);
    }

    private void handleRegister() {
        String username = txtUsername.getText().trim();
        String fullName = txtFullName.getText().trim();
        String phone = txtPhone.getText().trim();
        String password = readPassword(txtPassword);
        String confirm = readPassword(txtConfirm);

        try {
            authService.register(username, password, confirm, fullName, phone);
            JOptionPane.showMessageDialog(this,
                    "Đăng ký thành công. Bạn có thể đăng nhập ngay.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Chưa thể đăng ký", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static String readPassword(JPasswordField field) {
        char[] chars = field.getPassword();
        String value = new String(chars);
        Arrays.fill(chars, '\0');
        return value;
    }
}
