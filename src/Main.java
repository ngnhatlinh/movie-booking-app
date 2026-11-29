import javax.swing.SwingUtilities;

import view.auth.LoginFrame;
import view.theme.AppTheme;

/** Điểm khởi động ứng dụng. Chỉ mở màn hình đăng nhập, không chứa logic nghiệp vụ. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppTheme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
