package lms.screen.admin;

/**
 * Thông tin phiên đăng nhập của Quản trị viên (Administrator) dùng nội bộ trong tầng giao diện.
 */
public record AdminInfo(
		int id,
		String userName,
		String name,
		String address,
		String phoneNo,
		String role) {
}
