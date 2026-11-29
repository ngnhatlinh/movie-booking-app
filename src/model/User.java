package model;

/** Tài khoản người dùng. Trường password chỉ có trong bản stub; code thật dùng PasswordHash. */
public class User {
    private int userId;
    private String username;
    private String password;
    private String fullName;
    private String phone;
    private String role = "CUSTOMER";
    private boolean active = true;

    public User() {}

    public User(int userId, String username, String password, String fullName, String phone, String role) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public void setUserId(int v) { userId = v; }
    public String getUsername() { return username; }
    public void setUsername(String v) { username = v; }
    public String getPassword() { return password; }
    public void setPassword(String v) { password = v; }
    public String getFullName() { return fullName; }
    public void setFullName(String v) { fullName = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { phone = v; }
    public String getRole() { return role; }
    public void setRole(String v) { role = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { active = v; }
    public boolean isAdmin() { return "ADMIN".equals(role); }
}
