package lms.screen.admin;

import lms.database.DatabaseOperations;
import lms.screen.common.BookCatalogPanel;
import lms.screen.util.ViewListener;

/**
 * Panel giám sát Kho sách thư viện dành cho Administrator (chỉ xem và tìm kiếm).
 * Toàn bộ giao diện và hành vi kế thừa từ {@link BookCatalogPanel} ở chế độ quản lý
 * (thẻ thống kê + bộ lọc trạng thái); lớp này chỉ chọn nguồn dữ liệu.
 */
public final class AdminBooksPanel extends BookCatalogPanel {
	private static final long serialVersionUID = 1L;

	public AdminBooksPanel(boolean demoMode, AdminMockData mockData, ViewListener listener) {
		super(demoMode ? mockData::getAllMockBooks : databaseSource(), listener, true);
	}

	/** Administrator không có đối tượng Person nên truy vấn trực tiếp qua DatabaseOperations (theo README). */
	private static BookSource databaseSource() {
		return DatabaseOperations::getAllBooks;
	}
}
