package view.customer;

import model.Movie;
import view.theme.AppTheme;

import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Thẻ phim: poster (hoặc khung màu nếu chưa có ảnh), tên, thể loại, thời lượng, đạo diễn. */
public class MovieCard extends JPanel {

    private static final int WIDTH = 200;
    private static final int POSTER_HEIGHT = 230;
    private static final Color[] PLACEHOLDER_COLORS = {
            new Color(0x2B2B2B), new Color(0x5A3E2B), new Color(0x2F4A3F), new Color(0x3A3A5C)
    };

    public MovieCard(Movie movie, Consumer<Movie> onOpen) {
        setLayout(new BorderLayout());
        setBackground(AppTheme.CARD);
        setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(WIDTH, POSTER_HEIGHT + 130));

        add(buildPoster(movie), BorderLayout.NORTH);
        add(buildInfo(movie), BorderLayout.CENTER);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onOpen.accept(movie);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                setBorder(BorderFactory.createLineBorder(AppTheme.RED, 2));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
            }
        };
        attachListener(this, mouse);
    }

    /** Gắn cùng một listener cho thẻ và các thành phần con, để bấm vào đâu trên thẻ cũng mở được phim. */
    private static void attachListener(Component c, MouseAdapter listener) {
        c.addMouseListener(listener);
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                attachListener(child, listener);
            }
        }
    }

    private JComponent buildPoster(Movie movie) {
        Image image = loadPoster(movie.getPosterPath());
        if (image != null) {
            JLabel label = new JLabel(new ImageIcon(image.getScaledInstance(WIDTH, POSTER_HEIGHT, Image.SCALE_SMOOTH)));
            label.setPreferredSize(new Dimension(WIDTH, POSTER_HEIGHT));
            return label;
        }

        JLabel placeholder = new JLabel(initials(movie.getTitle()), JLabel.CENTER);
        placeholder.setOpaque(true);
        placeholder.setBackground(PLACEHOLDER_COLORS[Math.abs(movie.getTitle().hashCode()) % PLACEHOLDER_COLORS.length]);
        placeholder.setForeground(Color.WHITE);
        placeholder.setFont(new Font("Segoe UI", Font.BOLD, 40));
        placeholder.setPreferredSize(new Dimension(WIDTH, POSTER_HEIGHT));
        return placeholder;
    }

    private JComponent buildInfo(Movie movie) {
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(AppTheme.CARD);
        info.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel title = new JLabel("<html><body style='width:" + (WIDTH - 24) + "px'><b>"
                + escape(movie.getTitle()) + "</b></body></html>");
        title.setFont(AppTheme.FONT_BODY);
        title.setForeground(AppTheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        info.add(title);
        info.add(Box.createVerticalStrut(6));
        info.add(muted(nz(movie.getGenre())));
        info.add(muted(movie.getDuration() + " phút"));
        info.add(muted("Đạo diễn: " + nz(movie.getDirector())));
        return info;
    }

    private static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(AppTheme.FONT_SMALL);
        label.setForeground(AppTheme.TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static Image loadPoster(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        ImageIcon icon = new ImageIcon(path);
        return icon.getIconWidth() > 0 ? icon.getImage() : null;
    }

    private static String initials(String title) {
        if (title == null || title.isBlank()) {
            return "?";
        }
        String[] words = title.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, words.length); i++) {
            sb.append(Character.toUpperCase(words[i].charAt(0)));
        }
        return sb.toString();
    }

    private static String escape(String text) {
        return nz(text).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String nz(String text) {
        return text == null || text.isBlank() ? "Chưa có thông tin" : text;
    }
}
