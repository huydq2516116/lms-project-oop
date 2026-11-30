package lms.screen.util;

/**
 * Callback chung giữa panel con và màn hình chính: ngoài thanh trạng thái còn có thể
 * yêu cầu màn hình chính làm mới dữ liệu các tab khác khi có thay đổi.
 */
public interface ViewListener extends StatusListener {

	/**
	 * Kích hoạt làm mới dữ liệu chéo giữa các tab khi phát sinh giao dịch hoặc thay đổi dữ liệu
	 */
	void onDataChanged();
}
