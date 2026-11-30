package service;

import dao.UserDAO;
import dao.UserDAO.LoginResult;
import dao.UserDAO.LoginStatus;
import java.util.List;
import model.User;
import util.AppException;
import util.PasswordUtil;

/** Xử lý các chức năng tài khoản người dùng. */
public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    // Đăng nhập
    public User login(String username, String password) throws AppException {

        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            throw new AppException("Vui lòng nhập tài khoản và mật khẩu.");
        }

        LoginResult result = userDAO.authenticate(username.trim(), password);

        if (result.getStatus() == LoginStatus.INVALID_CREDENTIALS) {
            throw new AppException("Tên đăng nhập hoặc mật khẩu không đúng.");
        }

        if (result.getStatus() == LoginStatus.INACTIVE) {
            throw new AppException("Tài khoản đã bị khóa.");
        }

        return result.getUser();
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

        if (userDAO.findByUsername(username) != null) {
            throw new AppException(
                    "Tên đăng nhập đã tồn tại. Vui lòng chọn tên khác.");
        }

        User user = new User();
        user.setUsername(username);
        user.setFullName(fullName.trim());
        user.setPhone(phone);
        user.setRole("CUSTOMER");
        user.setActive(true);

        String passwordHash = PasswordUtil.hash(password);

        userDAO.insert(user, passwordHash);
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

        User user = findUser(userId);

        if (!userDAO.updateProfile(userId, fullName, phone)) {
            throw new AppException("Cập nhật thông tin thất bại.");
        }

        user.setFullName(fullName);
        user.setPhone(phone);

        return user;
    }

    // Đổi mật khẩu
    public void changePassword(int userId, String oldPassword,
                              String newPassword, String confirmPassword)
            throws AppException {

        if (oldPassword == null || oldPassword.isEmpty()) {
            throw new AppException("Vui lòng nhập mật khẩu hiện tại.");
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

        String newPasswordHash = PasswordUtil.hash(newPassword);

        if (!userDAO.changePassword(userId, oldPassword, newPasswordHash)) {
            throw new AppException("Mật khẩu hiện tại không đúng.");
        }
    }

    // Tìm kiếm người dùng (không hiển thị tài khoản Admin)
    public List<User> searchUsers(String keyword) {
        return userDAO.search(keyword);
    }

    // Khóa hoặc mở khóa tài khoản
    public void setUserActive(int userId, boolean active) throws AppException {

        User user = findUser(userId);

        if (user.isAdmin()) {
            throw new AppException("Không thể khóa tài khoản quản trị viên.");
        }

        if (!userDAO.setActive(userId, active)) {
            throw new AppException("Không thể cập nhật trạng thái tài khoản.");
        }
    }

    // Tìm tài khoản theo ID
    private User findUser(int userId) throws AppException {

        User user = userDAO.findById(userId);

        if (user == null) {
            throw new AppException("Không tìm thấy tài khoản.");
        }

        return user;
    }
}