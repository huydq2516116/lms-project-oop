package lms.screen;

import java.util.List;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import lms.database.DatabaseOperations;
import lms.screen.admin.AdminBooksPanel;
import lms.screen.admin.AdminDashboardPanel;
import lms.screen.admin.AdminInfo;
import lms.screen.admin.AdminLoanHistoryPanel;
import lms.screen.admin.AdminMockData;
import lms.screen.admin.ManageStaffPanel;
import lms.screen.util.ProfileFormPanel;
import lms.screen.util.UITheme;
import lms.screen.util.ViewListener;

/**
 * Màn hình chính dành cho Quản trị viên (Administrator) trong hệ thống LMS.
 * Phần khung (Sidebar, Header, StatusBar, CardLayout) nằm ở {@link RoleFrame};
 * lớp này chỉ khai báo các panel chức năng và xử lý callback đồng bộ giữa chúng.
 */
public final class AdministratorScreen extends RoleFrame implements ViewListener {
	private static final long serialVersionUID = 1L;

	private transient AdminInfo admin;

	private final AdminDashboardPanel pnlDashboard;
	private final ManageStaffPanel pnlStaff;
	private final AdminBooksPanel pnlBooks;
	private final AdminLoanHistoryPanel pnlHistory;

	/**
	 * Khởi tạo màn hình Administrator từ thông tin tài khoản đã đăng nhập.
	 */
	public AdministratorScreen(AdminInfo admin) {
		this(admin, false);
	}

	/**
	 * Khởi tạo màn hình Administrator (hỗ trợ chế độ demo offline nếu không kết nối được DB).
	 */
	public AdministratorScreen(AdminInfo admin, boolean demoMode) {
		super(demoMode);
		this.admin = admin != null
				? admin
				: new AdminInfo(1, "admin01", "Nguyễn Quản Trị", "Hà Nội", "0900112233", "admin");
		AdminMockData mockData = new AdminMockData();

		pnlDashboard = new AdminDashboardPanel(demoMode, mockData, this);
		pnlStaff = new ManageStaffPanel(demoMode, mockData, this);
		pnlBooks = new AdminBooksPanel(demoMode, mockData, this);
		pnlHistory = new AdminLoanHistoryPanel(demoMode, mockData, this);

		// Hồ sơ admin là record bất biến: sau khi lưu DB thì thay bằng bản mới
		JPanel pnlProfile = new ProfileFormPanel(
				new ProfileFormPanel.Info("Mã quản trị viên:", this.admin.id(), this.admin.name(), "Vai trò:",
						"Quản trị viên (Administrator)", this.admin.userName(), this.admin.address(),
						this.admin.phoneNo()),
				demoMode,
				(u, a, p) -> DatabaseOperations.updatePerson(this.admin.id(), u, a, p),
				(u, a, p) -> this.admin = new AdminInfo(
						this.admin.id(), u, this.admin.name(), a, p, this.admin.role()),
				this, this::onProfileUpdated);

		buildShell("LMS - Bàn Làm Việc Quản Trị Viên",
				"Quản trị viên (ID: #" + this.admin.id() + ")", this.admin.name(), "A",
				List.of(
						new NavItem("Tổng quan hệ thống", "Tổng quan hệ thống",
								"Theo dõi số liệu tổng hợp kho sách, độc giả, phiếu mượn và đặt giữ", pnlDashboard),
						new NavItem("Quản lý Nhân viên", "Quản lý Nhân viên",
								"Thêm tài khoản Clerk, Librarian và tra cứu, cập nhật thông tin nhân viên", pnlStaff),
						new NavItem("Kho sách thư viện", "Kho sách thư viện",
								"Xem toàn bộ sách trong thư viện và tìm kiếm theo tên, tác giả, chủ đề", pnlBooks),
						new NavItem("Lịch sử Mượn & Trả", "Lịch sử Mượn & Trả",
								"Theo dõi toàn bộ lịch sử phiếu mượn, tình trạng trả sách và tiền phạt", pnlHistory),
						new NavItem("Hồ sơ cá nhân", "Hồ sơ cá nhân",
								"Xem và cập nhật thông tin liên hệ của quản trị viên", pnlProfile)));
	}

	@Override
	protected String getDisplayName() {
		return UITheme.safeText(admin.name(), admin.userName());
	}

	@Override
	protected String getSessionHint() {
		return "Phiên đăng nhập: " + admin.userName() + " (Quản trị viên)";
	}

	@Override
	protected void loadAllDataAsync() {
		pnlDashboard.loadDashboardAsync();
		pnlStaff.loadStaffListAsync();
		pnlBooks.loadBooksAsync("ALL", "");
		pnlHistory.loadLoansAsync();
	}

	// =========================================================================
	// TRIỂN KHAI CALLBACK ĐỒNG BỘ GIỮA CÁC PANEL CON
	// =========================================================================

	@Override
	public void onDataChanged() {
		loadAllDataAsync();
	}

	/**
	 * Hàm main để chạy thử giao diện AdministratorScreen ở chế độ Demo Offline
	 */
	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			AdminInfo demoAdmin = new AdminInfo(
					1, "admin01", "Nguyễn Quản Trị", "1 Đại Cồ Việt, Hà Nội", "0900112233", "admin");
			new AdministratorScreen(demoAdmin, true);
		});
	}
}
