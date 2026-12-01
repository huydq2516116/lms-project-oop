package lms.screen;

import java.util.List;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import lms.person.Librarian;
import lms.screen.librarian.LibrarianMockData;
import lms.screen.librarian.ManageBooksPanel;
import lms.screen.staff.StaffBorrowersPanel;
import lms.screen.staff.StaffCirculationPanel;
import lms.screen.staff.StaffHoldsPanel;
import lms.screen.staff.StaffViewListener;
import lms.screen.util.ProfileFormPanel;
import lms.screen.util.UITheme;

/**
 * Màn hình chính dành cho Thủ thư (Librarian) trong hệ thống LMS.
 * Phần khung (Sidebar, Header, StatusBar, CardLayout) nằm ở {@link RoleFrame};
 * lớp này chỉ khai báo các panel chức năng và xử lý callback đồng bộ giữa chúng.
 */
public final class LibrarianScreen extends RoleFrame implements StaffViewListener {
	private static final long serialVersionUID = 1L;

	private final transient Librarian librarian;

	private final ManageBooksPanel pnlBooks;
	private final StaffCirculationPanel pnlCirculation;
	private final StaffBorrowersPanel pnlBorrowers;
	private final StaffHoldsPanel pnlHolds;

	/**
	 * Khởi tạo màn hình Librarian từ tài khoản đã đăng nhập.
	 */
	public LibrarianScreen(Librarian librarian) {
		this(librarian, false);
	}

	/**
	 * Khởi tạo màn hình Librarian (hỗ trợ chế độ demo offline nếu không kết nối được DB).
	 */
	public LibrarianScreen(Librarian librarian, boolean demoMode) {
		super(demoMode);
		this.librarian = librarian != null
				? librarian
				: new Librarian(3, 101, "librarian01", "123456", "Phạm Thu Hà", "Hà Nội", "0901234567", 12000000);
		LibrarianMockData mockData = new LibrarianMockData(this.librarian.getId());

		pnlBooks = new ManageBooksPanel(this.librarian, demoMode, mockData, this);
		pnlCirculation = new StaffCirculationPanel(this.librarian, demoMode, mockData, this);
		pnlBorrowers = new StaffBorrowersPanel(this.librarian, demoMode, mockData, this);
		pnlHolds = new StaffHoldsPanel(this.librarian, demoMode, mockData, this);
		JPanel pnlProfile = ProfileFormPanel.forPerson(this.librarian, "Mã thủ thư:", "Số phòng (Office No):",
				String.valueOf(this.librarian.getOfficeNo()), demoMode, this, this::onProfileUpdated);

		buildShell("LMS - Bàn Làm Việc Thủ Thư",
				"Thủ thư (ID: #" + this.librarian.getId() + ")", this.librarian.getName(), "L",
				List.of(
						new NavItem("Quản lý Kho sách", "Quản lý Kho sách",
								"Tìm kiếm, thêm mới, cập nhật và quản lý trạng thái đầu sách", pnlBooks),
						new NavItem("Mượn & Trả sách", "Quản lý Mượn & Trả sách",
								"Lập phiếu mượn, nhận trả sách và ghi nhận thanh toán tiền phạt", pnlCirculation),
						new NavItem("Quản lý Độc giả", "Quản lý Độc giả",
								"Tìm kiếm, thêm mới và cập nhật thông tin độc giả", pnlBorrowers),
						new NavItem("Yêu cầu đặt giữ", "Yêu cầu đặt giữ sách",
								"Xử lý yêu cầu giữ sách hoặc hủy đặt giữ cho độc giả", pnlHolds),
						new NavItem("Hồ sơ cá nhân", "Hồ sơ cá nhân",
								"Xem và cập nhật thông tin liên hệ của thủ thư", pnlProfile)));
	}

	@Override
	protected String getDisplayName() {
		return UITheme.safeText(librarian.getName(), librarian.getUserName());
	}

	@Override
	protected String getSessionHint() {
		return "Phiên đăng nhập: " + librarian.getUserName() + " (Phòng #" + librarian.getOfficeNo() + ")";
	}

	@Override
	protected void loadAllDataAsync() {
		pnlBooks.loadBooksAsync("ALL", "");
		pnlCirculation.loadLoansAsync();
		pnlBorrowers.loadBorrowersAsync();
		pnlHolds.loadHoldRequestsAsync();
	}

	// =========================================================================
	// TRIỂN KHAI CALLBACK ĐỒNG BỘ GIỮA CÁC PANEL CON
	// =========================================================================

	@Override
	public void onDataChanged() {
		pnlBooks.loadBooksAsync("ALL", "");
		pnlCirculation.loadLoansAsync();
		pnlHolds.loadHoldRequestsAsync();
	}

	/**
	 * Hàm main để chạy thử giao diện LibrarianScreen ở chế độ Demo Offline
	 */
	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			Librarian demoLibrarian = new Librarian(
					3, 101, "thuhapham", "123456", "Phạm Thu Hà", "25 Lý Thường Kiệt, Hà Nội", "0901234567", 12000000);
			new LibrarianScreen(demoLibrarian, true);
		});
	}
}
