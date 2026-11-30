package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Movie;

/** Database operations for dbo.Movies. */
public class MovieDAO {
    private static final String COLUMNS =
            "MovieID, Title, Genre, Duration, Director, PosterPath, Description, IsActive";

    public List<Movie> findAll(boolean includeHidden) {
        return search("", includeHidden);
    }

    public List<Movie> search(String keyword, boolean includeHidden) {
        String term = keyword == null ? "" : keyword.trim();

        String sql = "SELECT " + COLUMNS + " FROM dbo.Movies "
                + "WHERE (? = '' OR Title LIKE ? OR Genre LIKE ?) "
                + (includeHidden ? "" : "AND IsActive = 1 ")
                + "ORDER BY Title";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, term);
            p.setString(2, "%" + term + "%");
            p.setString(3, "%" + term + "%");

            try (ResultSet rs = p.executeQuery()) {
                List<Movie> movies = new ArrayList<>();

                while (rs.next()) {
                    movies.add(map(rs));
                }

                return movies;
            }
        } catch (SQLException ex) {
            throw new DatabaseException("tìm danh sách phim", ex);
        }
    }

    public Movie findById(int movieId) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT " + COLUMNS + " FROM dbo.Movies WHERE MovieID = ?")) {

            p.setInt(1, movieId);

            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DatabaseException("tìm phim", ex);
        }
    }

    public int insert(Movie movie) {
        String sql = "INSERT INTO dbo.Movies "
                + "(Title, Genre, Duration, Director, PosterPath, Description) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            bind(p, movie);
            p.executeUpdate();

            try (ResultSet keys = p.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("SQL Server did not return the new movie ID.");
                }

                movie.setMovieId(keys.getInt(1));
                return movie.getMovieId();
            }
        } catch (SQLException ex) {
            throw new DatabaseException("thêm phim", ex);
        }
    }

    public boolean update(Movie movie) {
        String sql = "UPDATE dbo.Movies SET Title=?, Genre=?, Duration=?, "
                + "Director=?, PosterPath=?, Description=? WHERE MovieID=?";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            bind(p, movie);
            p.setInt(7, movie.getMovieId());

            return p.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new DatabaseException("cập nhật phim", ex);
        }
    }

    public boolean setActive(int movieId, boolean active) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE dbo.Movies SET IsActive=? WHERE MovieID=?")) {

            p.setBoolean(1, active);
            p.setInt(2, movieId);

            return p.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new DatabaseException("cập nhật trạng thái phim", ex);
        }
    }

    // Xóa phim khỏi database nếu phim không có dữ liệu liên quan
    public boolean delete(int movieId) {
        String sql = "DELETE FROM dbo.Movies WHERE MovieID = ?";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, movieId);
            return p.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new DatabaseException("xóa phim", ex);
        }
    }

    private static void bind(PreparedStatement p, Movie m) throws SQLException {
        p.setString(1, m.getTitle());
        p.setString(2, m.getGenre());
        p.setInt(3, m.getDuration());
        p.setString(4, m.getDirector());
        p.setString(5, m.getPosterPath());
        p.setString(6, m.getDescription());
    }

    private static Movie map(ResultSet rs) throws SQLException {
        Movie m = new Movie();

        m.setMovieId(rs.getInt("MovieID"));
        m.setTitle(rs.getString("Title"));
        m.setGenre(rs.getString("Genre"));
        m.setDuration(rs.getInt("Duration"));
        m.setDirector(rs.getString("Director"));
        m.setPosterPath(rs.getString("PosterPath"));
        m.setDescription(rs.getString("Description"));
        m.setActive(rs.getBoolean("IsActive"));

        return m;
    }
}