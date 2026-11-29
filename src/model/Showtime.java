package model;

import java.time.LocalDateTime;

public class Showtime {
    private int showtimeId;
    private int movieId;
    private String movieTitle;
    private int roomId;
    private String roomName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double basePrice;
    private boolean active = true;

    public int getShowtimeId() { return showtimeId; }
    public void setShowtimeId(int v) { showtimeId = v; }
    public int getMovieId() { return movieId; }
    public void setMovieId(int v) { movieId = v; }
    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String v) { movieTitle = v; }
    public int getRoomId() { return roomId; }
    public void setRoomId(int v) { roomId = v; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String v) { roomName = v; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime v) { startTime = v; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime v) { endTime = v; }
    public double getBasePrice() { return basePrice; }
    public void setBasePrice(double v) { basePrice = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { active = v; }
}
