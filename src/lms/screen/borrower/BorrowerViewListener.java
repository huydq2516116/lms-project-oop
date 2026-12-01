package lms.screen.borrower;

import lms.screen.util.StatusListener;

/**
 * Callback giao tiếp và đồng bộ dữ liệu giữa các panel con và màn hình chính BorrowerScreen.
 */
public interface BorrowerViewListener extends StatusListener {

	/**
	 * Cập nhật số lượng sách đang mượn lên thẻ thống kê
	 */
	void onBorrowedCountChanged(int count);

	/**
	 * Cập nhật tổng số phiếu mượn lên thẻ thống kê
	 */
	void onLoansCountChanged(int count);

	/**
	 * Cập nhật số lượng yêu cầu đặt giữ lên thẻ thống kê
	 */
	void onHoldsCountChanged(int count);

	/**
	 * Kích hoạt tải lại danh sách đặt giữ khi người dùng đặt giữ thành công ở CatalogPanel
	 */
	void onHoldPlaced();
}
