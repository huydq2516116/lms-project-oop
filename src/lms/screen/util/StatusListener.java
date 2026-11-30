package lms.screen.util;

import java.awt.Color;

/**
 * Giao diện tối thiểu mà mọi panel cần từ màn hình chính: đẩy thông báo lên thanh trạng thái.
 * Các *ViewListener của từng vai trò mở rộng interface này.
 */
public interface StatusListener {

	/**
	 * Cập nhật thông báo trên thanh trạng thái dưới cùng
	 */
	void onStatusUpdate(String message, Color color);
}
