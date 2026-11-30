package lms.screen;

import java.util.List;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import lms.person.Borrower;
import lms.screen.borrower.BorrowedPanel;
import lms.screen.borrower.BorrowerMockData;
import lms.screen.borrower.BorrowerViewListener;
import lms.screen.borrower.CatalogPanel;
import lms.screen.borrower.HoldsPanel;
import lms.screen.borrower.LoansPanel;
import lms.screen.util.ProfileFormPanel;
import lms.screen.util.UITheme;

/**
 * Màn hình chính dành cho Độc giả (Borrower) trong hệ thống LMS.
 * Phần khung (Sidebar, Header, StatusBar, CardLayout) nằm ở {@link RoleFrame};
 * lớp này chỉ khai báo các panel chức năng và xử lý callback đồng bộ giữa chúng.
 */
public final class BorrowerScreen extends RoleFrame implements BorrowerViewListener {
	private static final long serialVersionUID = 1L;

	private final transient Borrower borrower;

	private final CatalogPanel pnlCatalog;
	private final BorrowedPanel pnlBorrowed;
	private final LoansPanel pnlLoans;
	private final HoldsPanel pnlHolds;

	/**
	 * Khởi tạo màn hình Borrower từ tài khoản đã đăng nhập.
	 */
	public BorrowerScreen(Borrower borrower) {
		this(borrower, false);
	}

	/**
	 * Khởi tạo màn hình Borrower (hỗ trợ chế độ demo offline nếu không kết nối được DB).
	 */
	public BorrowerScreen(Borrower borrower, boolean demoMode) {
		super(demoMode);
		this.borrower = borrower != null
				? borrower
				: new Borrower(1, "borrower01", "123456", "Nguyễn Văn An", "Hà Nội", "0912345678");
		BorrowerMockData mockData = new BorrowerMockData(this.borrower.getId());

		pnlCatalog = new CatalogPanel(this.borrower, demoMode, mockData, this);
		pnlBorrowed = new BorrowedPanel(this.borrower, demoMode, mockData, this);
		pnlLoans = new LoansPanel(this.borrower, demoMode, mockData, this);
		pnlHolds = new HoldsPanel(this.borrower, demoMode, mockData, this);
		JPanel pnlProfile = ProfileFormPanel.forPerson(this.borrower, "Mã độc giả:", null, null,
				demoMode, this, this::onProfileUpdated);

		buildShell("LMS - Cổng Thông Tin Độc Giả",
				"Độc giả (ID: #" + this.borrower.getId() + ")", this.borrower.getName(), "B",
				List.of(
						new NavItem("Tra cứu sách", "Tra cứu & Đặt giữ sách",
								"Tìm kiếm sách trong thư viện và tạo yêu cầu đặt giữ trực tuyến", pnlCatalog),
						new NavItem("Sách đang mượn", "Sách đang mượn",
								"Danh sách các đầu sách hiện tại bạn đang mượn từ thư viện", pnlBorrowed),
						new NavItem("Lịch sử mượn", "Lịch sử phiếu mượn",
								"Theo dõi ngày mượn, ngày trả và trạng thái tiền phạt", pnlLoans),
						new NavItem("Yêu cầu đặt giữ", "Yêu cầu đặt giữ sách",
								"Quản lý các yêu cầu giữ sách bạn đã gửi", pnlHolds),
						new NavItem("Hồ sơ cá nhân", "Hồ sơ cá nhân",
								"Xem và cập nhật thông tin liên hệ của độc giả", pnlProfile)));
	}

	@Override
	protected String getDisplayName() {
		return UITheme.safeText(borrower.getName(), borrower.getUserName());
	}

	@Override
	protected String getSessionHint() {
		return "Phiên đăng nhập: " + borrower.getUserName();
	}

	@Override
	protected void loadAllDataAsync() {
		pnlCatalog.loadBooksAsync("ALL", "");
		pnlBorrowed.loadBorrowedBooksAsync();
		pnlLoans.loadLoansAsync();
		pnlHolds.loadHoldRequestsAsync();
	}

	// =========================================================================
	// TRIỂN KHAI CALLBACK ĐỒNG BỘ GIỮA CÁC PANEL CON
	// =========================================================================

	@Override
	public void onBorrowedCountChanged(int count) {
		pnlCatalog.updateBorrowedCount(count);
	}

	@Override
	public void onLoansCountChanged(int count) {
		pnlCatalog.updateLoansCount(count);
	}

	@Override
	public void onHoldsCountChanged(int count) {
		pnlCatalog.updateHoldsCount(count);
	}

	@Override
	public void onHoldPlaced() {
		pnlHolds.loadHoldRequestsAsync();
	}

	/**
	 * Hàm main để chạy thử giao diện BorrowerScreen ở chế độ Demo Offline
	 */
	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			Borrower demoBorrower = new Borrower(
					1, "nguyenan", "123456", "Nguyễn Văn An", "1 Đại Cồ Việt, Hà Nội", "0912345678");
			new BorrowerScreen(demoBorrower, true);
		});
	}
}
