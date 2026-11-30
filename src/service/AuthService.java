package service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.User;
import util.AppException;

/** Xử lý các chức năng tài khoản người dùng. */
public class AuthService {

    // Đăng nhập
    public User login(String username, String password) throws AppException {
        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return null;
        }

        username = username.trim();

        for (User u : SampleData.USERS) {
            if (u.getUsername().equalsIgnoreCase(username)
                    && u.getPassword().equals(password)) {

                if (!u.isActive()) {
                    throw new AppException(
                            "Tài khoản đang bị khóa. Vui lòng liên hệ quản trị viên.");
                }

                return u;
            }
        }

        return null;
    }

    // Đăng ký tài khoản
    public void register(String username, String password, String confirmPassword,
                        String fullName, String phone) throws AppException {

        if (username == null || username.trim().length() < 3) {
            throw new AppException("Tên đăng nhập phải có ít nhất 3 ký tự.");
        }

        username = username.trim();

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new AppException("Vui lòng nhập họ tên.");
        }

        if (password == null || password.length() < 6) {
            throw new AppException("Mật khẩu phải có ít nhất 6 ký tự.");
        }

        if (confirmPassword == null || !password.equals(confirmPassword)) {
            throw new AppException("Mật khẩu nhập lại không khớp.");
        }

        phone = phone == null ? "" : phone.trim();

        if (!phone.isEmpty() && !phone.matches("[0-9]{10}")) {
            throw new AppException("Số điện thoại phải gồm 10 chữ số.");
        }

        for (User u : SampleData.USERS) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                throw new AppException(
                        "Tên đăng nhập đã tồn tại. Vui lòng chọn tên khác.");
            }
        }

        SampleData.USERS.add(new User(
                SampleData.nextId(),
                username,
                password,
                fullName.trim(),
                phone,
                "CUSTOMER"
        ));
    }

    // Cập nhật thông tin cá nhân
    public User updateProfile(int userId, String fullName, String phone)
            throws AppException {

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new AppException("Họ tên không được để trống.");
        }

        fullName = fullName.trim();
        phone = phone == null ? "" : phone.trim();

        if (!phone.isEmpty() && !phone.matches("[0-9]{10}")) {
            throw new AppException("Số điện thoại phải gồm 10 chữ số.");
        }

        User u = findUser(userId);

        u.setFullName(fullName);
        u.setPhone(phone);

        return u;
    }

    // Đổi mật khẩu
    public void changePassword(int userId, String oldPassword,
                              String newPassword, String confirmPassword)
            throws AppException {

        User u = findUser(userId);

        if (oldPassword == null || !u.getPassword().equals(oldPassword)) {
            throw new AppException("Mật khẩu hiện tại không đúng.");
        }

        if (newPassword == null || newPassword.length() < 6) {
            throw new AppException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }

        if (confirmPassword == null || !newPassword.equals(confirmPassword)) {
            throw new AppException("Mật khẩu nhập lại không khớp.");
        }

        if (oldPassword.equals(newPassword)) {
            throw new AppException("Mật khẩu mới phải khác mật khẩu hiện tại.");
        }

        u.setPassword(newPassword);
    }

    // Tìm kiếm người dùng (không hiển thị tài khoản Admin)
    public List<User> searchUsers(String keyword) throws AppException {
    String k = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
    List<User> result = new ArrayList<>();

    for (User u : SampleData.USERS) {
        if (u.isAdmin()) {
            continue;
        }

        // Nếu nhập số thì tìm chính xác theo ID
        if (!k.isEmpty() && k.matches("\\d+")) {
            try {
                int id = Integer.parseInt(k);
                if (u.getUserId() == id) {
                    result.add(u);
                }
            } catch (NumberFormatException e) {
                // Bỏ qua nếu số quá lớn
            }
        } else {
            // Nếu nhập chữ thì tìm theo tên hoặc tài khoản
            if (k.isEmpty()
                    || u.getUsername().toLowerCase(Locale.ROOT).contains(k)
                    || u.getFullName().toLowerCase(Locale.ROOT).contains(k)) {
                result.add(u);
            }
        }
    }

    return result;
}

    // Khóa hoặc mở khóa tài khoản
    public void setUserActive(int userId, boolean active) throws AppException {

        User u = findUser(userId);

        if (u.isAdmin()) {
            throw new AppException("Không thể khóa tài khoản quản trị viên.");
        }

        u.setActive(active);
    }

    // Tìm tài khoản theo ID
    private static User findUser(int userId) throws AppException {

        for (User u : SampleData.USERS) {
            if (u.getUserId() == userId) {
                return u;
            }
        }

        throw new AppException("Không tìm thấy tài khoản.");
    }
}