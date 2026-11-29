package lms.screen.admin;

import java.awt.Color;

/**
 * Callback giao tiếp và đồng bộ dữ liệu giữa các panel con và màn hình chính AdministratorScreen.
 */
public interface AdminViewListener {

	/**
	 * Cập nhật thông báo trên thanh trạng thái dưới cùng
	 */
	void onStatusUpdate(String message, Color color);

	/**
	 * Kích hoạt làm mới dữ liệu chéo giữa các tab khi có thay đổi
	 */
	void onDataChanged();

	/**
	 * Cập nhật tên/username hiển thị ở Sidebar và StatusBar khi lưu hồ sơ thành công
	 */
	void onProfileUpdated();
}
