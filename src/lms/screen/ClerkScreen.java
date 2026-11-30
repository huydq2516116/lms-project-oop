package lms.screen;

import java.util.List;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import lms.person.Clerk;
import lms.screen.clerk.ClerkCirculationPanel;
import lms.screen.common.BookCatalogPanel;
import lms.screen.staff.StaffBorrowersPanel;
import lms.screen.staff.StaffHoldsPanel;
import lms.screen.staff.StaffMockData;
import lms.screen.staff.StaffViewListener;
import lms.screen.util.ProfileFormPanel;
import lms.screen.util.UITheme;

/**
 * Màn hình chính dành cho Nhân viên trực quầy (Clerk) trong hệ thống LMS.
 * Phần khung (Sidebar, Header, StatusBar, CardLayout) nằm ở {@link RoleFrame};
 * lớp này chỉ khai báo các panel chức năng và xử lý callback đồng bộ giữa chúng.
 */
public final class ClerkScreen extends RoleFrame implements StaffViewListener {
	private static final long serialVersionUID = 1L;

	private final transient Clerk clerk;

	private final ClerkCirculationPanel pnlCirculation;
	private final StaffBorrowersPanel pnlBorrowers;
	private final StaffHoldsPanel pnlHolds;
	private final BookCatalogPanel pnlCatalog;

	/**
	 * Khởi tạo màn hình Clerk từ tài khoản đã đăng nhập.
	 */
	public ClerkScreen(Clerk clerk) {
		this(clerk, false);
	}

	/**
	 * Khởi tạo màn hình Clerk (hỗ trợ chế độ demo offline nếu không kết nối được DB).
	 */
	public ClerkScreen(Clerk clerk, boolean demoMode) {
		super(demoMode);
		this.clerk = clerk != null
				? clerk
				: new Clerk(2, 1, "clerk01", "123456", "Trần Thị Minh", "Hà Nội", "0987654321", 8500000);
		StaffMockData mockData = new StaffMockData(this.clerk.getId());

		pnlCirculation = new ClerkCirculationPanel(this.clerk, demoMode, mockData, this);
		pnlBorrowers = new StaffBorrowersPanel(this.clerk, demoMode, mockData, this);
		pnlHolds = new StaffHoldsPanel(this.clerk, demoMode, mockData, this);
		pnlCatalog = new BookCatalogPanel(
				demoMode ? mockData::getAllMockBooks : BookCatalogPanel.sourceOf(this.clerk), this, false);
		JPanel pnlProfile = ProfileFormPanel.forPerson(this.clerk, "Mã nhân viên:", "Số quầy (Desk No):",
				String.valueOf(this.clerk.getDeskNo()), demoMode, this, this::onProfileUpdated);

		buildShell("LMS - Bàn Làm Việc Nhân Viên Quầy",
				"Nhân viên quầy (ID: #" + this.clerk.getId() + ")", this.clerk.getName(), "C",
				List.of(
						new NavItem("Mượn & Trả sách", "Quản lý Mượn & Trả sách",
								"Lập phiếu mượn, nhận trả sách và ghi nhận thanh toán tiền phạt", pnlCirculation),
						new NavItem("Quản lý Độc giả", "Quản lý Độc giả",
								"Tìm kiếm, thêm mới và cập nhật thông tin độc giả", pnlBorrowers),
						new NavItem("Yêu cầu đặt giữ", "Yêu cầu đặt giữ sách",
								"Xử lý yêu cầu giữ sách hoặc hủy đặt giữ cho độc giả", pnlHolds),
						new NavItem("Tra cứu kho sách", "Tra cứu kho sách",
								"Tìm kiếm đầu sách và kiểm tra tình trạng sẵn có tại quầy", pnlCatalog),
						new NavItem("Hồ sơ cá nhân", "Hồ sơ cá nhân",
								"Xem và cập nhật thông tin liên hệ của nhân viên", pnlProfile)));
	}

	@Override
	protected String getDisplayName() {
		return UITheme.safeText(clerk.getName(), clerk.getUserName());
	}

	@Override
	protected String getSessionHint() {
		return "Phiên đăng nhập: " + clerk.getUserName() + " (Quầy #" + clerk.getDeskNo() + ")";
	}

	@Override
	protected void loadAllDataAsync() {
		pnlCirculation.loadLoansAsync();
		pnlBorrowers.loadBorrowersAsync();
		pnlHolds.loadHoldRequestsAsync();
		pnlCatalog.loadBooksAsync("ALL", "");
	}

	// =========================================================================
	// TRIỂN KHAI CALLBACK ĐỒNG BỘ GIỮA CÁC PANEL CON
	// =========================================================================

	@Override
	public void onPendingHoldsCountChanged(int count) {
		pnlCirculation.updatePendingHoldsCount(count);
	}

	@Override
	public void onDataChanged() {
		pnlCirculation.loadLoansAsync();
		pnlHolds.loadHoldRequestsAsync();
		pnlCatalog.loadBooksAsync("ALL", "");
	}

	/**
	 * Hàm main để chạy thử giao diện ClerkScreen ở chế độ Demo Offline
	 */
	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			Clerk demoClerk = new Clerk(
					2, 1, "minhtt", "123456", "Trần Thị Minh", "15 Hai Bà Trưng, Hà Nội", "0987654321", 8500000);
			new ClerkScreen(demoClerk, true);
		});
	}
}
