package lms.screen.staff;

import lms.screen.util.ViewListener;

/**
 * Callback giữa các panel nghiệp vụ dùng chung của nhân viên (Clerk, Librarian) và màn hình chính.
 */
public interface StaffViewListener extends ViewListener {

	/**
	 * Cập nhật số yêu cầu đặt giữ chờ xử lý (vai trò nào có thẻ thống kê này thì ghi đè, mặc định bỏ qua)
	 */
	default void onPendingHoldsCountChanged(int count) {
	}
}
