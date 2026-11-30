package view.customer;

import model.Ticket;
import service.BookingService;
import util.AppException;
import util.Formatter;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Danh sách vé. readOnly = false: khách xem, thanh toán vé đang giữ, hủy vé.
 * readOnly = true: admin xem vé của một khách, không thao tác.
 */
public class MyTicketsPanel extends JPanel {

    private final int userId;
    private final boolean readOnly;
    private final BookingService bookingService = new BookingService();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Mã vé", "Phim", "Phòng", "Giờ chiếu", "Ghế", "Tổng tiền", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final StyledButton btnPay = new StyledButton("Thanh toán", StyledButton.Kind.PRIMARY);
    private final StyledButton btnCancel = new StyledButton("Hủy vé", StyledButton.Kind.SECONDARY);
    private List<Ticket> tickets = new ArrayList<>();

    public MyTicketsPanel(int userId, boolean readOnly) {
        super(new BorderLayout(0, AppTheme.PAD));
        this.userId = userId;
        this.readOnly = readOnly;
        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));

        JLabel title = new JLabel(readOnly ? "Vé của khách hàng" : "Vé của tôi");
        title.setFont(AppTheme.FONT_SUBTITLE);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        StyledButton btnRefresh = new StyledButton("Làm mới", StyledButton.Kind.SECONDARY);
        btnRefresh.addActionListener(e -> reload());
        actions.add(btnRefresh);
        if (!readOnly) {
            btnPay.addActionListener(e -> pay());
            btnCancel.addActionListener(e -> cancel());
            actions.add(btnCancel);
            actions.add(btnPay);
        }
        bar.add(actions, BorderLayout.EAST);

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateButtons();
        });

        add(bar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        reload();
    }

    /** Trạng thái vé dạng chữ tiếng Việt, dùng chung cho các màn hình. */
    public static String statusText(String status) {
        return switch (status) {
            case "PENDING" -> "Chờ thanh toán";
            case "CONFIRMED" -> "Đã thanh toán";
            case "CANCELLED" -> "Đã hủy";
            case "EXPIRED" -> "Hết hạn giữ ghế";
            default -> status;
        };
    }

    public void reload() {
        try {
            tickets = bookingService.getMyTickets(userId);
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            tickets = new ArrayList<>();
        }
        model.setRowCount(0);
        for (Ticket t : tickets) {
            model.addRow(new Object[]{
                    t.getTicketCode(),
                    t.getMovieTitle(),
                    t.getRoomName(),
                    Formatter.dateTime(t.getStartTime()),
                    t.getSeatNumbers(),
                    Formatter.money(t.getTotalAmount()),
                    statusText(t.getStatus())
            });
        }
        updateButtons();
    }

    private Ticket selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tickets.get(table.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        Ticket t = selected();
        btnPay.setEnabled(!readOnly && t != null && "PENDING".equals(t.getStatus()));
        btnCancel.setEnabled(!readOnly && t != null && "CONFIRMED".equals(t.getStatus()) && t.isCancellable());
    }

    private void pay() {
        Ticket t = selected();
        if (t == null) return;
        new CheckoutDialog(SwingUtilities.getWindowAncestor(this), t, this::reload).setVisible(true);
    }

    private void cancel() {
        Ticket t = selected();
        if (t == null) return;
        int choice = JOptionPane.showConfirmDialog(this,
                "Hủy vé " + t.getTicketCode() + " (" + t.getMovieTitle() + ")?\nGhế sẽ được trả lại cho khách khác.",
                "Xác nhận hủy vé", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            bookingService.cancelTicket(t.getTicketId(), userId);
            JOptionPane.showMessageDialog(this, "Đã hủy vé.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            reload();
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Chưa thể hủy vé", JOptionPane.WARNING_MESSAGE);
        }
    }
}
