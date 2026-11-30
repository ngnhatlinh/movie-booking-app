package view.theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Nút bấm bo góc theo kiểu chung. PRIMARY là nút chính (đỏ), SECONDARY là nút phụ (viền xám). */
public class StyledButton extends JButton {

    public enum Kind { PRIMARY, SECONDARY }

    private final Kind kind;

    public StyledButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));
        setForeground(kind == Kind.PRIMARY ? Color.WHITE : AppTheme.TEXT);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill = kind == Kind.PRIMARY ? AppTheme.RED : Color.WHITE;
        if (!isEnabled()) {
            fill = AppTheme.BORDER;
        } else if (getModel().isPressed()) {
            fill = fill.darker();
        } else if (getModel().isRollover()) {
            fill = kind == Kind.PRIMARY ? AppTheme.RED_HOVER : AppTheme.BG;
        }

        int w = getWidth() - 1;
        int h = getHeight() - 1;
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w, h, AppTheme.RADIUS, AppTheme.RADIUS);
        if (kind == Kind.SECONDARY) {
            g2.setColor(AppTheme.BORDER);
            g2.drawRoundRect(0, 0, w, h, AppTheme.RADIUS, AppTheme.RADIUS);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
