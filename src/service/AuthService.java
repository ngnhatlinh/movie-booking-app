package service;

import model.User;
import util.AppException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** STUB: đăng nhập và tài khoản trên dữ liệu mẫu. Code thật do nhóm B viết, dùng DAO và PBKDF2. */
public class AuthService {

    public User login(String username, String password) throws AppException {
        for (User u : SampleData.USERS) {
            if (u.getUsername().equals(username) && u.getPassword().equals(password)) {
                if (!u.isActive()) {
                    throw new AppException("Tài khoản đang bị khóa. Vui lòng liên hệ quản trị viên.");
                }
                return u;
            }
        }
        return null;
    }

    public void register(String username, String password, String confirmPassword,
                         String fullName, String phone) throws AppException {
        if (username == null || username.trim().length() < 3) {
            throw new AppException("Tên đăng nhập phải có ít nhất 3 ký tự.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new AppException("Vui lòng nhập họ tên.");
        }
        if (password == null || password.length() < 6) {
            throw new AppException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        if (!password.equals(confirmPassword)) {
            throw new AppException("Mật khẩu nhập lại không khớp.");
        }
        for (User u : SampleData.USERS) {
            if (u.getUsername().equalsIgnoreCase(username.trim())) {
                throw new AppException("Tên đăng nhập đã tồn tại. Vui lòng chọn tên khác.");
            }
        }
        SampleData.USERS.add(new User(SampleData.nextId(), username.trim(), password,
                fullName.trim(), phone == null ? "" : phone.trim(), "CUSTOMER"));
    }

    public User updateProfile(int userId, String fullName, String phone) throws AppException {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new AppException("Họ tên không được để trống.");
        }
        User u = findUser(userId);
        u.setFullName(fullName.trim());
        u.setPhone(phone == null ? "" : phone.trim());
        return u;
    }

    public void changePassword(int userId, String oldPassword, String newPassword, String confirmPassword)
            throws AppException {
        User u = findUser(userId);
        if (!u.getPassword().equals(oldPassword)) {
            throw new AppException("Mật khẩu hiện tại không đúng.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new AppException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new AppException("Mật khẩu nhập lại không khớp.");
        }
        u.setPassword(newPassword);
    }

    public List<User> searchUsers(String keyword) throws AppException {
        String k = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<User> result = new ArrayList<>();
        for (User u : SampleData.USERS) {
            if (u.isAdmin()) continue;
            if (k.isEmpty()
                    || u.getUsername().toLowerCase(Locale.ROOT).contains(k)
                    || u.getFullName().toLowerCase(Locale.ROOT).contains(k)) {
                result.add(u);
            }
        }
        return result;
    }

    public void setUserActive(int userId, boolean active) throws AppException {
        findUser(userId).setActive(active);
    }

    private static User findUser(int userId) throws AppException {
        for (User u : SampleData.USERS) {
            if (u.getUserId() == userId) return u;
        }
        throw new AppException("Không tìm thấy tài khoản.");
    }
}
