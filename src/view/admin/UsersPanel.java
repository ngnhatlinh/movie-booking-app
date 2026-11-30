package view.admin;

import model.User;
import service.AuthService;
import util.AppException;
import view.customer.MyTicketsPanel;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dialog.ModalityType;
import java.awt.Font;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** Danh sách khách hàng: tìm kiếm, xem vé đã đặt, khóa hoặc mở tài khoản. */
public class UsersPanel extends JPanel implements Reloadable {

    private final AuthService authService = new AuthService();
    private final JTextField txtSearch = new JTextField(22);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Tên đăng nhập", "Họ tên", "Số điện thoại", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<User> users = new ArrayList<>();

    public UsersPanel() {
        super(new BorderLayout(0, AppTheme.PAD));
        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));

        StyledButton btnSearch = new StyledButton("Tìm", StyledButton.Kind.SECONDARY);
        StyledButton btnTickets = new StyledButton("Xem vé đã đặt", StyledButton.Kind.SECONDARY);
        StyledButton btnToggle = new StyledButton("Khóa / mở tài khoản", StyledButton.Kind.SECONDARY);
        btnSearch.addActionListener(e -> reload());
        txtSearch.addActionListener(e -> reload());
        btnTickets.addActionListener(e -> showTickets());
        btnToggle.addActionListener(e -> toggleUser());

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(new JLabel("Tìm theo tên hoặc tên đăng nhập"));
        left.add(txtSearch);
        left.add(btnSearch);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(btnToggle);
        right.add(btnTickets);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);

        add(bar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        reload();
    }

    @Override
    public void reload() {
        try {
            users = authService.searchUsers(txtSearch.getText());
            model.setRowCount(0);
            for (User u : users) {
                model.addRow(new Object[]{
                        u.getUserId(), u.getUsername(), u.getFullName(),
                        u.getPhone() == null ? "" : u.getPhone(),
                        u.isActive() ? "Đang hoạt động" : "Đã khóa"
                });
            }
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    private User selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : users.get(table.convertRowIndexToModel(row));
    }

    private void showTickets() {
        User u = selected();
        if (u == null) {
            warn("Vui lòng chọn một khách hàng trong bảng.");
            return;
        }
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Vé của " + u.getFullName(), ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        dialog.add(new MyTicketsPanel(u.getUserId(), true), BorderLayout.CENTER);
        dialog.setSize(900, 420);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void toggleUser() {
        User u = selected();
        if (u == null) {
            warn("Vui lòng chọn một khách hàng trong bảng.");
            return;
        }
        boolean newState = !u.isActive();
        String question = newState
                ? "Mở lại tài khoản " + u.getUsername() + "?"
                : "Khóa tài khoản " + u.getUsername() + "?\nKhách sẽ không đăng nhập được cho đến khi được mở lại.";
        int choice = JOptionPane.showConfirmDialog(this, question, "Xác nhận",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            authService.setUserActive(u.getUserId(), newState);
            reload();
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Chú ý", JOptionPane.WARNING_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }
}
