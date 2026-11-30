package model;

/** Ghế kèm trạng thái theo suất chiếu: FREE, BOOKED hoặc INACTIVE. */
public class Seat {
    private final int seatId;
    private final int roomId;
    private final String seatNumber;
    private final String seatType;
    private final double surcharge;
    private final String status;

    public Seat(int seatId, int roomId, String seatNumber, String seatType, double surcharge, String status) {
        this.seatId = seatId;
        this.roomId = roomId;
        this.seatNumber = seatNumber;
        this.seatType = seatType;
        this.surcharge = surcharge;
        this.status = status;
    }

    public int getSeatId() { return seatId; }
    public int getRoomId() { return roomId; }
    public String getSeatNumber() { return seatNumber; }
    public String getSeatType() { return seatType; }
    public double getSurcharge() { return surcharge; }
    public String getStatus() { return status; }
}
