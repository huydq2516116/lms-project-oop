package lms.screen.admin;

import java.awt.Dimension;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.formdev.flatlaf.FlatClientProperties;

import lms.database.DatabaseOperations;
import lms.database.DatabaseOperations.ClerkInfo;
import lms.database.DatabaseOperations.LibrarianInfo;
import lms.database.DatabaseOperations.PersonInfo;
import lms.screen.admin.AdminMockData.StaffItem;
import lms.screen.util.Async;
import lms.screen.util.ServiceCall;
import lms.screen.util.TablePanel;
import lms.screen.util.TextSearch;
import lms.screen.util.UITheme;
import lms.screen.util.ViewListener;

/**
 * Panel Quản lý Nhân viên (Clerk & Librarian) dành cho Administrator.
 * Hỗ trợ thêm Clerk, thêm Librarian, tra cứu nhân viên theo username và cập nhật liên hệ.
 */
public final class ManageStaffPanel extends TablePanel<StaffItem> {
	private static final long serialVersionUID = 1L;

	private final boolean demoMode;
	private final transient AdminMockData mockData;

	/** Backend chỉ tra cứu được từng nhân viên theo username nên các kết quả đã tra được lưu lại ở đây. */
	private final transient List<StaffItem> onlineStaffCache = new ArrayList<>();

	private final JTextField txtSearchStaff;
	private final JComboBox<String> cboRoleFilter = UITheme.createCombo(
			new String[] { "Tất cả", "Clerk", "Librarian" }, 130, 36);
	private final JButton btnAddClerk = UITheme.createPrimaryButton("Thêm Clerk");
	private final JButton btnAddLibrarian = UITheme.createPrimaryButton("Thêm Librarian");
	private final JButton btnUpdateContact = UITheme.createSecondaryButton("Cập nhật liên hệ");

	public ManageStaffPanel(boolean demoMode, AdminMockData mockData, ViewListener listener) {
		super(new String[] { "ID", "Họ tên", "Username", "Vai trò", "Lương (VNĐ)", "Quầy / Phòng", "Địa chỉ",
				"Số điện thoại" }, listener);
		this.demoMode = demoMode;
		this.mockData = mockData;

		table.getColumnModel().getColumn(0).setMaxWidth(65);
		table.getColumnModel().getColumn(1).setPreferredWidth(150);
		table.getColumnModel().getColumn(2).setPreferredWidth(110);
		table.getColumnModel().getColumn(3).setMaxWidth(95);
		table.getColumnModel().getColumn(4).setPreferredWidth(110);
		table.getColumnModel().getColumn(5).setMaxWidth(95);

		txtSearchStaff = UITheme.createStyledTextField("", demoMode
				? "Tìm theo tên, username hoặc ID nhân viên..."
				: "Nhập chính xác username để tra cứu nhân viên từ hệ thống...");
		txtSearchStaff.addActionListener(e -> lookupOrFilterStaffAction());
		cboRoleFilter.addActionListener(e -> loadStaffListAsync());

		JButton btnSearch = UITheme.createPrimaryButton(demoMode ? "Tìm kiếm" : "Tra cứu");
		btnSearch.setPreferredSize(new Dimension(105, 36));
		btnSearch.addActionListener(e -> lookupOrFilterStaffAction());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(95, 36));
		btnRefresh.addActionListener(e -> {
			txtSearchStaff.setText("");
			cboRoleFilter.setSelectedIndex(0);
			loadStaffListAsync();
		});

		btnUpdateContact.setPreferredSize(new Dimension(150, 36));
		btnUpdateContact.addActionListener(e -> updateStaffContactAction());
		btnAddClerk.setPreferredSize(new Dimension(130, 36));
		btnAddClerk.addActionListener(e -> openAddStaffDialog("clerk"));
		btnAddLibrarian.setPreferredSize(new Dimension(145, 36));
		btnAddLibrarian.addActionListener(e -> openAddStaffDialog("librarian"));

		JLabel lblNote = new JLabel(demoMode
				? "Chế độ Demo Offline: Hiển thị danh sách nhân viên mẫu (Clerk & Librarian)."
				: "Lưu ý: Backend hiện hỗ trợ thêm mới Clerk/Librarian và tra cứu nhân viên theo username.");
		lblNote.setFont(UITheme.FONT_STATUS);
		lblNote.setForeground(UITheme.TEXT_MUTED);

		layoutAsSearchPage(UITheme.createSearchCard(txtSearchStaff, cboRoleFilter, btnSearch, btnRefresh), lblNote,
				UITheme.createActionBar(btnUpdateContact, btnAddClerk, btnAddLibrarian));
	}

	// =========================================================================
	// TẢI & TRA CỨU DỮ LIỆU NHÂN VIÊN
	// =========================================================================

	/** Hiển thị danh sách theo bộ lọc hiện tại (chỉ xử lý trong bộ nhớ nên không cần luồng nền). */
	public void loadStaffListAsync() {
		String roleFilter = getSelectedRoleFilter();
		String keyword = txtSearchStaff.getText().trim();

		if (demoMode) {
			List<StaffItem> result = mockData.getMockStaff(roleFilter, keyword);
			setItems(result);
			listener.onStatusUpdate("Đã tải " + result.size() + " nhân viên.", UITheme.TEXT_MUTED);
		} else {
			setItems(filterOnlineCache(roleFilter, keyword));
		}
	}

	private void lookupOrFilterStaffAction() {
		String keyword = txtSearchStaff.getText().trim();
		if (demoMode || keyword.isEmpty()) {
			loadStaffListAsync();
			return;
		}

		listener.onStatusUpdate("Đang tra cứu nhân viên \"" + keyword + "\"...", UITheme.PRIMARY_COLOR);
		Async.call(() -> fetchStaffByUsername(keyword), found -> {
			if (found == null) {
				UITheme.showWarning(this, "Không tìm thấy Clerk hoặc Librarian với username: \"" + keyword + "\".");
				listener.onStatusUpdate("Không tìm thấy nhân viên \"" + keyword + "\".", UITheme.WARNING_COLOR);
				return;
			}
			upsertOnlineCache(found);
			loadStaffListAsync();
			listener.onStatusUpdate("Đã tìm thấy nhân viên \"" + found.name() + "\".", UITheme.SUCCESS_COLOR);
		}, ex -> {
			listener.onStatusUpdate("Lỗi tra cứu nhân viên: " + ex.getMessage(), UITheme.DANGER_COLOR);
			UITheme.showError(this, "Không thể tra cứu nhân viên:\n" + ex.getMessage());
		});
	}

	private StaffItem fetchStaffByUsername(String username) throws SQLException {
		PersonInfo info = DatabaseOperations.getPersonInfo(username);
		if (info == null || info.role() == null) {
			return null;
		}
		String roleLower = info.role().toLowerCase();
		if ("clerk".equals(roleLower)) {
			ClerkInfo clerkInfo = DatabaseOperations.getClerkInfo(info.id());
			double salary = clerkInfo != null ? clerkInfo.salary() : 0.0;
			int deskNo = clerkInfo != null ? clerkInfo.deskNo() : 0;
			return new StaffItem(info.id(), info.name(), info.userName(), "clerk",
					salary, deskNo, info.address(), info.phoneNo());
		}
		if ("librarian".equals(roleLower)) {
			LibrarianInfo libInfo = DatabaseOperations.getLibrarianInfo(info.id());
			double salary = libInfo != null ? libInfo.salary() : 0.0;
			int officeNo = libInfo != null ? libInfo.officeNo() : 0;
			return new StaffItem(info.id(), info.name(), info.userName(), "librarian",
					salary, officeNo, info.address(), info.phoneNo());
		}
		return null;
	}

	// =========================================================================
	// THÊM & CẬP NHẬT NHÂN VIÊN
	// =========================================================================

	private void openAddStaffDialog(String roleLower) {
		boolean isClerk = "clerk".equals(roleLower);
		String roleTitle = isClerk ? "Clerk (Nhân viên quầy)" : "Librarian (Thủ thư)";
		String roomLabel = isClerk ? "Số quầy (Desk No):" : "Số phòng (Office No):";

		JTextField txtUsername = UITheme.createStyledTextField("", "Nhập tên đăng nhập...");
		JPasswordField txtPassword = new JPasswordField(24);
		txtPassword.setFont(UITheme.FONT_REGULAR);
		txtPassword.setPreferredSize(new Dimension(280, 36));
		txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
		txtPassword.putClientProperty(FlatClientProperties.STYLE, "arc: 8; showRevealButton: true");

		JTextField txtName = UITheme.createStyledTextField("", "Nhập họ và tên...");
		JTextField txtAddress = UITheme.createStyledTextField("", "Nhập địa chỉ...");
		JTextField txtPhone = UITheme.createStyledTextField("", "Nhập số điện thoại...");
		JTextField txtSalary = UITheme.createStyledTextField("", "Ví dụ: 9000000");
		JTextField txtLocationNo = UITheme.createStyledTextField("", isClerk ? "Ví dụ: 1" : "Ví dụ: 101");

		if (!UITheme.showForm(this, "Thêm " + roleTitle,
				"Tên đăng nhập:", txtUsername,
				"Mật khẩu:", txtPassword,
				"Họ và tên:", txtName,
				"Địa chỉ:", txtAddress,
				"Số điện thoại:", txtPhone,
				"Mức lương (VNĐ):", txtSalary,
				roomLabel, txtLocationNo)) {
			return;
		}

		String username = txtUsername.getText().trim();
		String password = new String(txtPassword.getPassword()).trim();
		String name = txtName.getText().trim();
		String address = txtAddress.getText().trim();
		String phone = txtPhone.getText().trim();

		if (username.isEmpty() || password.isEmpty() || name.isEmpty()) {
			UITheme.showWarning(this, "Tên đăng nhập, mật khẩu và họ tên là bắt buộc!");
			return;
		}
		if (!phone.isEmpty() && !UITheme.isValidPhone(phone)) {
			UITheme.showWarning(this, "Số điện thoại không hợp lệ (chỉ gồm số, 8-15 ký tự)!");
			return;
		}

		double salary;
		int locationNo;
		try {
			salary = Double.parseDouble(txtSalary.getText().trim());
			locationNo = Integer.parseInt(txtLocationNo.getText().trim());
			if (salary < 0 || locationNo <= 0) {
				UITheme.showWarning(this, "Mức lương phải >= 0 và số quầy/phòng phải là số dương!");
				return;
			}
		} catch (NumberFormatException ex) {
			UITheme.showWarning(this, "Mức lương và số quầy/phòng phải là số hợp lệ!");
			return;
		}

		double finalSalary = salary;
		int finalLocationNo = locationNo;
		// Nhân viên vừa tạo được đọc lại ở luồng nền, rồi nạp vào cache trên luồng giao diện
		AtomicReference<StaffItem> created = new AtomicReference<>();
		ServiceCall.on(this, listener)
				.disabling(btnAddClerk, btnAddLibrarian, btnUpdateContact).busy("Đang thêm " + roleTitle + "...")
				.success("Thêm " + roleTitle + " thành công!")
				.successDialog("Đã thêm tài khoản " + roleTitle + " \"" + name + "\" thành công!")
				.then(() -> {
					if (created.get() != null) {
						upsertOnlineCache(created.get());
					}
					loadStaffListAsync();
				})
				.failure("Lỗi thêm nhân viên", "Không thể thêm nhân viên mới")
				.run(() -> {
					if (demoMode) {
						mockData.addMockStaff(username, name, address, phone, roleLower, finalSalary, finalLocationNo);
					} else {
						// CSDL không có ràng buộc UNIQUE nên kiểm tra trùng tên đăng nhập ở đây
						if (DatabaseOperations.getPersonInfo(username) != null) {
							throw new SQLException("Tên đăng nhập \"" + username + "\" đã tồn tại, hãy chọn tên khác.");
						}
						DatabaseOperations.createPerson(
								username, password, name, address, phone, roleLower, finalSalary, finalLocationNo);
						created.set(fetchStaffByUsername(username));
					}
				});
	}

	private void updateStaffContactAction() {
		StaffItem selected = requireSelection("Vui lòng chọn một nhân viên trong bảng để cập nhật!");
		if (selected == null) {
			return;
		}

		JLabel lblId = UITheme.createFormLabel(
				"Mã nhân viên: #" + selected.id() + " (" + formatRole(selected.role()) + ")");
		lblId.setFont(UITheme.FONT_BOLD);
		lblId.setForeground(UITheme.PRIMARY_COLOR);

		JTextField txtUsername = UITheme.createStyledTextField(selected.userName(), "Nhập tên đăng nhập...");
		JTextField txtAddress = UITheme.createStyledTextField(selected.address(), "Nhập địa chỉ...");
		JTextField txtPhone = UITheme.createStyledTextField(selected.phoneNo(), "Nhập số điện thoại...");

		if (!UITheme.showForm(this, "Cập nhật thông tin liên hệ",
				lblId, UITheme.createFormLabel("Họ và tên: " + UITheme.safeText(selected.name(), "-")),
				"Tên đăng nhập:", txtUsername,
				"Địa chỉ:", txtAddress,
				"Số điện thoại:", txtPhone)) {
			return;
		}

		String newUsername = txtUsername.getText().trim();
		String newAddress = txtAddress.getText().trim();
		String newPhone = txtPhone.getText().trim();

		if (newUsername.isEmpty()) {
			UITheme.showWarning(this, "Tên đăng nhập không được để trống!");
			return;
		}
		if (!newPhone.isEmpty() && !UITheme.isValidPhone(newPhone)) {
			UITheme.showWarning(this, "Số điện thoại không hợp lệ (chỉ gồm số, 8-15 ký tự)!");
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnAddClerk, btnAddLibrarian, btnUpdateContact).busy("Đang cập nhật thông tin nhân viên...")
				.success("Cập nhật liên hệ nhân viên thành công!")
				.successDialog("Đã cập nhật thông tin cho nhân viên #" + selected.id() + ".")
				.then(() -> {
					if (!demoMode) {
						upsertOnlineCache(new StaffItem(selected.id(), selected.name(), newUsername, selected.role(),
								selected.salary(), selected.deskOrOfficeNo(), newAddress, newPhone));
					}
					loadStaffListAsync();
				})
				.failure("Lỗi cập nhật", "Không thể cập nhật thông tin")
				.run(() -> {
					if (demoMode) {
						mockData.updateMockStaffContact(selected.id(), newUsername, newAddress, newPhone);
					} else {
						PersonInfo sameName = DatabaseOperations.getPersonInfo(newUsername);
						if (sameName != null && sameName.id() != selected.id()) {
							throw new SQLException("Tên đăng nhập \"" + newUsername + "\" đã tồn tại, hãy chọn tên khác.");
						}
						DatabaseOperations.updatePerson(selected.id(), newUsername, newAddress, newPhone);
					}
				});
	}

	// =========================================================================
	// TIỆN ÍCH NỘI BỘ
	// =========================================================================

	private String getSelectedRoleFilter() {
		return switch (cboRoleFilter.getSelectedIndex()) {
			case 1 -> "clerk";
			case 2 -> "librarian";
			default -> "all";
		};
	}

	private List<StaffItem> filterOnlineCache(String roleFilter, String keyword) {
		List<StaffItem> filtered = new ArrayList<>();
		for (StaffItem item : onlineStaffCache) {
			if (!"all".equals(roleFilter) && !item.role().equalsIgnoreCase(roleFilter)) {
				continue;
			}
			if (!TextSearch.matchesAny(keyword, item.userName(), item.name())) {
				continue;
			}
			filtered.add(item);
		}
		return filtered;
	}

	private void upsertOnlineCache(StaffItem item) {
		for (int i = 0; i < onlineStaffCache.size(); i++) {
			if (onlineStaffCache.get(i).id() == item.id()) {
				onlineStaffCache.set(i, item);
				return;
			}
		}
		onlineStaffCache.add(item);
	}

	@Override
	protected Object[] toRow(StaffItem item) {
		String locationLabel = "clerk".equalsIgnoreCase(item.role())
				? "Quầy #" + item.deskOrOfficeNo()
				: "Phòng #" + item.deskOrOfficeNo();
		return new Object[] {
				item.id(),
				UITheme.safeText(item.name(), "-"),
				item.userName(),
				formatRole(item.role()),
				NumberFormat.getNumberInstance(Locale.US).format((long) item.salary()),
				locationLabel,
				UITheme.safeText(item.address(), "-"),
				UITheme.safeText(item.phoneNo(), "-")
		};
	}

	private String formatRole(String role) {
		if ("clerk".equalsIgnoreCase(role)) {
			return "Clerk";
		}
		if ("librarian".equalsIgnoreCase(role)) {
			return "Librarian";
		}
		return UITheme.safeText(role, "-");
	}
}
