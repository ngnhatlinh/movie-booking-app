package view.admin;

import java.awt.BorderLayout;
import java.awt.Dialog.ModalityType;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import model.Room;
import model.Seat;
import service.CatalogService;
import util.AppException;
import view.customer.SeatMapPanel;
import view.theme.AppTheme;
import view.theme.StyledButton;

/** Quản lý phòng chiếu: thêm, đổi tên, xóa, ngừng hoạt động, xem sơ đồ ghế. */
public class RoomsPanel extends JPanel implements Reloadable {

    private final CatalogService catalogService = new CatalogService();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Tên phòng", "Số ghế", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Room> rooms = new ArrayList<>();

    public RoomsPanel() {
        super(new BorderLayout(0, AppTheme.PAD));
        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(
                AppTheme.PAD * 2, AppTheme.PAD * 2,
                AppTheme.PAD * 2, AppTheme.PAD * 2));

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));

        JLabel title = new JLabel("Phòng chiếu");
        title.setFont(AppTheme.FONT_SUBTITLE);

        StyledButton btnAdd = new StyledButton("Thêm phòng", StyledButton.Kind.PRIMARY);
        StyledButton btnRename = new StyledButton("Đổi tên", StyledButton.Kind.SECONDARY);
        StyledButton btnSeats = new StyledButton("Xem sơ đồ ghế", StyledButton.Kind.SECONDARY);
        StyledButton btnToggle = new StyledButton("Ngừng / mở hoạt động", StyledButton.Kind.SECONDARY);
        StyledButton btnDelete = new StyledButton("Xóa phòng", StyledButton.Kind.SECONDARY);

        btnAdd.addActionListener(e -> addRoom());
        btnRename.addActionListener(e -> renameRoom());
        btnSeats.addActionListener(e -> showSeats());
        btnToggle.addActionListener(e -> toggleRoom());
        btnDelete.addActionListener(e -> deleteRoom());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnDelete);
        actions.add(btnToggle);
        actions.add(btnSeats);
        actions.add(btnRename);
        actions.add(btnAdd);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(title, BorderLayout.WEST);
        bar.add(actions, BorderLayout.EAST);

        add(bar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        reload();
    }

    @Override
    public void reload() {
        try {
            rooms = catalogService.getRooms(true);
            model.setRowCount(0);
            for (Room r : rooms) {
                model.addRow(new Object[]{
                    r.getRoomId(),
                    r.getRoomName(),
                    r.getSeatCount(),
                    r.isActive() ? "Đang hoạt động" : "Ngừng hoạt động"
                });
            }
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    private Room selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : rooms.get(table.convertRowIndexToModel(row));
    }

    private void addRoom() {
        String name = JOptionPane.showInputDialog(
                this, "Tên phòng mới:", "Thêm phòng", JOptionPane.PLAIN_MESSAGE);
        if (name == null) return;

        Room room = new Room();
        room.setRoomName(name.trim());
        save(room, "Đã thêm phòng. Phòng mới có 20 ghế mẫu (A1 đến D5).");
    }

    private void renameRoom() {
        Room r = selected();
        if (r == null) {
            warn("Vui lòng chọn một phòng trong bảng.");
            return;
        }

        String name = JOptionPane.showInputDialog(this, "Tên phòng:", r.getRoomName());
        if (name == null) return;

        Room room = new Room();
        room.setRoomId(r.getRoomId());
        room.setRoomName(name.trim());
        save(room, "Đã đổi tên phòng.");
    }

    private void save(Room room, String successMessage) {
        try {
            catalogService.saveRoom(room);
            reload();
            JOptionPane.showMessageDialog(
                    this, successMessage, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException ex) {
            warn(ex.getMessage());
        }
    }

    private void showSeats() {
        Room r = selected();
        if (r == null) {
            warn("Vui lòng chọn một phòng trong bảng.");
            return;
        }

        try {
            List<Seat> seats = catalogService.getRoomSeats(r.getRoomId());
            JDialog dialog = new JDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Sơ đồ ghế - " + r.getRoomName() + " (chỉ xem)",
                    ModalityType.APPLICATION_MODAL);

            dialog.setLayout(new BorderLayout());
            dialog.add(new SeatMapPanel(seats, () -> { }), BorderLayout.CENTER);
            dialog.setSize(640, 560);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    private void toggleRoom() {
        Room r = selected();
        if (r == null) {
            warn("Vui lòng chọn một phòng trong bảng.");
            return;
        }

        boolean newState = !r.isActive();
        String question = newState
                ? "Mở lại hoạt động cho " + r.getRoomName() + "?"
                : "Ngừng hoạt động " + r.getRoomName() + "?\nCác suất chiếu đã có vẫn được giữ.";

        int choice = JOptionPane.showConfirmDialog(
                this, question, "Xác nhận",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) return;

        try {
            catalogService.setRoomActive(r.getRoomId(), newState);
            reload();
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    // Xóa phòng chiếu
    private void deleteRoom() {
        Room r = selected();

        if (r == null) {
            warn("Vui lòng chọn một phòng trong bảng.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa phòng \"" + r.getRoomName() + "\"?\n\n"
                + "Phòng sẽ bị xóa khỏi cơ sở dữ liệu nếu không có dữ liệu liên quan.\n"
                + "Thao tác này không thể hoàn tác.",
                "Xác nhận xóa phòng",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) return;

        try {
            catalogService.deleteRoom(r.getRoomId());
            reload();

            JOptionPane.showMessageDialog(
                    this,
                    "Đã xóa phòng chiếu.",
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException ex) {
            error(ex.getMessage());
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Chú ý", JOptionPane.WARNING_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }
}