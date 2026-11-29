package model;

public class Room {
    private int roomId;
    private String roomName;
    private int seatCount;
    private boolean active = true;

    public int getRoomId() { return roomId; }
    public void setRoomId(int v) { roomId = v; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String v) { roomName = v; }
    public int getSeatCount() { return seatCount; }
    public void setSeatCount(int v) { seatCount = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { active = v; }
}
