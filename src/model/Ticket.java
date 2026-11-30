package model;

import java.time.LocalDateTime;
import java.util.List;

/** Vé đặt: trạng thái PENDING, CONFIRMED, CANCELLED hoặc EXPIRED. */
public class Ticket {
    private int ticketId;
    private String ticketCode;
    private int userId;
    private int showtimeId;
    private String movieTitle;
    private String roomName;
    private LocalDateTime startTime;
    private List<Integer> seatIds = List.of();
    private String seatNumbers;
    private double totalAmount;
    private String status;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private String paymentMethod;
    private boolean cancellable;

    public int getTicketId() { return ticketId; }
    public void setTicketId(int v) { ticketId = v; }

    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String v) { ticketCode = v; }

    public int getUserId() { return userId; }
    public void setUserId(int v) { userId = v; }

    public int getShowtimeId() { return showtimeId; }
    public void setShowtimeId(int v) { showtimeId = v; }

    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String v) { movieTitle = v; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String v) { roomName = v; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime v) { startTime = v; }

    public List<Integer> getSeatIds() { return seatIds; }
    public void setSeatIds(List<Integer> v) { seatIds = v; }

    public String getSeatNumbers() { return seatNumbers; }
    public void setSeatNumbers(String v) { seatNumbers = v; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double v) { totalAmount = v; }

    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime v) { expiresAt = v; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { createdAt = v; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime v) { paidAt = v; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String v) { paymentMethod = v; }

    public boolean isCancellable() { return cancellable; }
    public void setCancellable(boolean v) { cancellable = v; }
}