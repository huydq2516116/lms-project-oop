package lms.screen.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatClientProperties;

import lms.database.DatabaseOperations;
import lms.database.DatabaseOperations.ClerkInfo;
import lms.database.DatabaseOperations.LibrarianInfo;
import lms.database.DatabaseOperations.PersonInfo;
import lms.screen.admin.AdminMockData.StaffItem;
import lms.screen.util.UITheme;

/**
 * Panel Quản lý Nhân viên (Clerk & Librarian) dành cho Administrator.
 * Hỗ trợ thêm Clerk, thêm Librarian, tra cứu nhân viên theo username và cập nhật liên hệ.
 */
public final class ManageStaffPanel extends JPanel {
	private static final long serialVersionUID = 1L;

	private final boolean demoMode;
	private final transient AdminMockData mockData;
	private final transient AdminViewListener listener;

	private final transient List<StaffItem> onlineStaffCache = new ArrayList<>();
	private transient List<StaffItem> displayedStaff = new ArrayList<>();

	private JTextField txtSearchStaff;
	private JComboBox<String> cboRoleFilter;
	private JTable tblStaff;
	private DefaultTableModel modelStaff;
	private JButton btnAddClerk;
	private JButton btnAddLibrarian;
	private JButton btnUpdateContact;

	public ManageStaffPanel(boolean demoMode, AdminMockData mockData, AdminViewListener listener) {
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.listener = listener;

		setLayout(new BorderLayout(0, 12));
		setOpaque(false);
		initUI();
	}

	private void initUI() {
		// --- Thanh tìm kiếm & lọc vai trò ---
		JPanel pnlSearchCard = UITheme.createWhiteCardPanel(new BorderLayout(10, 0));
		pnlSearchCard.setBorder(new EmptyBorder(12, 14, 12, 14));

		String placeholder = demoMode
				? "Tìm theo tên, username hoặc ID nhân viên..."
				: "Nhập chính xác username để tra cứu nhân viên từ hệ thống...";
		txtSearchStaff = UITheme.createStyledTextField("", placeholder);
		txtSearchStaff.setPreferredSize(new Dimension(0, 36));
		txtSearchStaff.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					lookupOrFilterStaffAction();
				}
			}
		});

		cboRoleFilter = new JComboBox<>(new String[] { "Tất cả", "Clerk", "Librarian" });
		cboRoleFilter.setFont(UITheme.FONT_REGULAR);
		cboRoleFilter.setPreferredSize(new Dimension(130, 36));
		cboRoleFilter.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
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

		JPanel pnlSearchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		pnlSearchControls.setOpaque(false);
		pnlSearchControls.add(cboRoleFilter);
		pnlSearchControls.add(btnSearch);
		pnlSearchControls.add(btnRefresh);

		pnlSearchCard.add(txtSearchStaff, BorderLayout.CENTER);
		pnlSearchCard.add(pnlSearchControls, BorderLayout.EAST);

		add(pnlSearchCard, BorderLayout.NORTH);

		// --- Bảng danh sách nhân viên ---
		String[] columns = { "ID", "Họ tên", "Username", "Vai trò", "Lương (VNĐ)", "Quầy / Phòng", "Địa chỉ", "Số điện thoại" };
		modelStaff = UITheme.createReadOnlyTableModel(columns);
		tblStaff = UITheme.createStyledTable(modelStaff);
		tblStaff.getColumnModel().getColumn(0).setMaxWidth(65);
		tblStaff.getColumnModel().getColumn(1).setPreferredWidth(150);
		tblStaff.getColumnModel().getColumn(2).setPreferredWidth(110);
		tblStaff.getColumnModel().getColumn(3).setMaxWidth(95);
		tblStaff.getColumnModel().getColumn(4).setPreferredWidth(110);
		tblStaff.getColumnModel().getColumn(5).setMaxWidth(95);

		JPanel pnlTableCard = UITheme.createWhiteCardPanel(new BorderLayout(0, 10));
		pnlTableCard.setBorder(new EmptyBorder(12, 14, 12, 14));

		String noteText = demoMode
				? "Chế độ Demo Offline: Hiển thị danh sách nhân viên mẫu (Clerk & Librarian)."
				: "Lưu ý: Backend hiện hỗ trợ thêm mới Clerk/Librarian và tra cứu nhân viên theo username.";
		JLabel lblNote = new JLabel(noteText);
		lblNote.setFont(UITheme.FONT_STATUS);
		lblNote.setForeground(UITheme.TEXT_MUTED);

		pnlTableCard.add(lblNote, BorderLayout.NORTH);
		pnlTableCard.add(new JScrollPane(tblStaff), BorderLayout.CENTER);

		// --- Panel nút chức năng ---
		JPanel pnlActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		pnlActions.setOpaque(false);

		btnUpdateContact = UITheme.createSecondaryButton("Cập nhật liên hệ");
		btnUpdateContact.setPreferredSize(new Dimension(150, 36));
		btnUpdateContact.addActionListener(e -> updateStaffContactAction());

		btnAddClerk = UITheme.createPrimaryButton("Thêm Clerk");
		btnAddClerk.setPreferredSize(new Dimension(130, 36));
		btnAddClerk.addActionListener(e -> openAddStaffDialog("clerk"));

		btnAddLibrarian = UITheme.createPrimaryButton("Thêm Librarian");
		btnAddLibrarian.setPreferredSize(new Dimension(145, 36));
		btnAddLibrarian.addActionListener(e -> openAddStaffDialog("librarian"));

		pnlActions.add(btnUpdateContact);
		pnlActions.add(btnAddClerk);
		pnlActions.add(btnAddLibrarian);
		pnlTableCard.add(pnlActions, BorderLayout.SOUTH);

		add(pnlTableCard, BorderLayout.CENTER);
	}

	// =========================================================================
	// TẢI & TRA CỨU DỮ LIỆU NHÂN VIÊN
	// =========================================================================

	public void loadStaffListAsync() {
		String roleFilter = getSelectedRoleFilter();
		String keyword = txtSearchStaff != null ? txtSearchStaff.getText().trim() : "";

		if (demoMode) {
			List<StaffItem> result = mockData.getMockStaff(roleFilter, keyword);
			renderStaffTable(result);
			listener.onStatusUpdate("Đã tải " + result.size() + " nhân viên.", UITheme.TEXT_MUTED);
		} else {
			List<StaffItem> filtered = filterOnlineCache(roleFilter, keyword);
			renderStaffTable(filtered);
		}
	}

	private void lookupOrFilterStaffAction() {
		if (demoMode) {
			loadStaffListAsync();
			return;
		}
		String keyword = txtSearchStaff.getText().trim();
		if (keyword.isEmpty()) {
			loadStaffListAsync();
			return;
		}

		listener.onStatusUpdate("Đang tra cứu nhân viên \"" + keyword + "\"...", UITheme.PRIMARY_COLOR);
		new Thread(() -> {
			try {
				StaffItem found = fetchStaffByUsername(keyword);
				SwingUtilities.invokeLater(() -> {
					if (found == null) {
						UITheme.showWarning(this,
								"Không tìm thấy Clerk hoặc Librarian với username: \"" + keyword + "\".");
						listener.onStatusUpdate("Không tìm thấy nhân viên \"" + keyword + "\".", UITheme.WARNING_COLOR);
						return;
					}
					upsertOnlineCache(found);
					loadStaffListAsync();
					listener.onStatusUpdate("Đã tìm thấy nhân viên \"" + found.name() + "\".", UITheme.SUCCESS_COLOR);
				});
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> {
					listener.onStatusUpdate("Lỗi tra cứu nhân viên: " + ex.getMessage(), UITheme.DANGER_COLOR);
					UITheme.showError(this, "Không thể tra cứu nhân viên:\n" + ex.getMessage());
				});
			}
		}).start();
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

		Object[] fields = {
				"Tên đăng nhập:", txtUsername,
				"Mật khẩu:", txtPassword,
				"Họ và tên:", txtName,
				"Địa chỉ:", txtAddress,
				"Số điện thoại:", txtPhone,
				"Mức lương (VNĐ):", txtSalary,
				roomLabel, txtLocationNo
		};

		int result = JOptionPane.showConfirmDialog(this, fields,
				"Thêm " + roleTitle, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (result != JOptionPane.OK_OPTION) {
			return;
		}

		String username = txtUsername.getText().trim();
		String password = new String(txtPassword.getPassword()).trim();
		String name = txtName.getText().trim();
		String address = txtAddress.getText().trim();
		String phone = txtPhone.getText().trim();
		String salaryRaw = txtSalary.getText().trim();
		String locationRaw = txtLocationNo.getText().trim();

		if (username.isEmpty() || password.isEmpty() || name.isEmpty()) {
			UITheme.showWarning(this, "Tên đăng nhập, mật khẩu và họ tên là bắt buộc!");
			return;
		}
		if (!phone.isEmpty() && !phone.matches("^[0-9+\\-\\s]{8,15}$")) {
			UITheme.showWarning(this, "Số điện thoại không hợp lệ (chỉ gồm số, 8-15 ký tự)!");
			return;
		}

		double salary;
		int locationNo;
		try {
			salary = Double.parseDouble(salaryRaw);
			locationNo = Integer.parseInt(locationRaw);
			if (salary < 0 || locationNo <= 0) {
				UITheme.showWarning(this, "Mức lương phải >= 0 và số quầy/phòng phải là số dương!");
				return;
			}
		} catch (NumberFormatException ex) {
			UITheme.showWarning(this, "Mức lương và số quầy/phòng phải là số hợp lệ!");
			return;
		}

		setActionButtonsEnabled(false);
		listener.onStatusUpdate("Đang thêm " + roleTitle + "...", UITheme.PRIMARY_COLOR);

		new Thread(() -> {
			try {
				if (demoMode) {
					mockData.addMockStaff(username, name, address, phone, roleLower, salary, locationNo);
				} else {
					DatabaseOperations.createPerson(
							username, password, name, address, phone, roleLower, salary, locationNo);
					StaffItem created = fetchStaffByUsername(username);
					if (created != null) {
						upsertOnlineCache(created);
					}
				}

				SwingUtilities.invokeLater(() -> {
					setActionButtonsEnabled(true);
					listener.onStatusUpdate("Thêm " + roleTitle + " thành công!", UITheme.SUCCESS_COLOR);
					JOptionPane.showMessageDialog(this,
							"Đã thêm tài khoản " + roleTitle + " \"" + name + "\" thành công!",
							"Thành công", JOptionPane.INFORMATION_MESSAGE);
					loadStaffListAsync();
				});
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> {
					setActionButtonsEnabled(true);
					listener.onStatusUpdate("Lỗi thêm nhân viên: " + ex.getMessage(), UITheme.DANGER_COLOR);
					UITheme.showError(this, "Không thể thêm nhân viên mới:\n" + ex.getMessage());
				});
			}
		}).start();
	}

	private void updateStaffContactAction() {
		int selectedRow = tblStaff.getSelectedRow();
		if (selectedRow < 0 || selectedRow >= displayedStaff.size()) {
			UITheme.showWarning(this, "Vui lòng chọn một nhân viên trong bảng để cập nhật!");
			return;
		}

		StaffItem selected = displayedStaff.get(selectedRow);
		JLabel lblId = UITheme.createFormLabel("Mã nhân viên: #" + selected.id() + " (" + formatRole(selected.role()) + ")");
		lblId.setFont(UITheme.FONT_BOLD);
		lblId.setForeground(UITheme.PRIMARY_COLOR);

		JLabel lblName = UITheme.createFormLabel("Họ và tên: " + UITheme.safeText(selected.name(), "-"));
		JTextField txtUsername = UITheme.createStyledTextField(selected.userName(), "Nhập tên đăng nhập...");
		JTextField txtAddress = UITheme.createStyledTextField(selected.address(), "Nhập địa chỉ...");
		JTextField txtPhone = UITheme.createStyledTextField(selected.phoneNo(), "Nhập số điện thoại...");

		Object[] fields = {
				lblId, lblName,
				"Tên đăng nhập:", txtUsername,
				"Địa chỉ:", txtAddress,
				"Số điện thoại:", txtPhone
		};

		int result = JOptionPane.showConfirmDialog(this, fields,
				"Cập nhật thông tin liên hệ", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (result != JOptionPane.OK_OPTION) {
			return;
		}

		String newUsername = txtUsername.getText().trim();
		String newAddress = txtAddress.getText().trim();
		String newPhone = txtPhone.getText().trim();

		if (newUsername.isEmpty()) {
			UITheme.showWarning(this, "Tên đăng nhập không được để trống!");
			return;
		}
		if (!newPhone.isEmpty() && !newPhone.matches("^[0-9+\\-\\s]{8,15}$")) {
			UITheme.showWarning(this, "Số điện thoại không hợp lệ (chỉ gồm số, 8-15 ký tự)!");
			return;
		}

		setActionButtonsEnabled(false);
		listener.onStatusUpdate("Đang cập nhật thông tin nhân viên...", UITheme.PRIMARY_COLOR);

		new Thread(() -> {
			try {
				if (demoMode) {
					mockData.updateMockStaffContact(selected.id(), newUsername, newAddress, newPhone);
				} else {
					DatabaseOperations.updatePerson(selected.id(), newUsername, newAddress, newPhone);
					upsertOnlineCache(new StaffItem(
							selected.id(), selected.name(), newUsername, selected.role(),
							selected.salary(), selected.deskOrOfficeNo(), newAddress, newPhone));
				}

				SwingUtilities.invokeLater(() -> {
					setActionButtonsEnabled(true);
					listener.onStatusUpdate("Cập nhật liên hệ nhân viên thành công!", UITheme.SUCCESS_COLOR);
					JOptionPane.showMessageDialog(this,
							"Đã cập nhật thông tin cho nhân viên #" + selected.id() + ".",
							"Thành công", JOptionPane.INFORMATION_MESSAGE);
					loadStaffListAsync();
				});
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> {
					setActionButtonsEnabled(true);
					listener.onStatusUpdate("Lỗi cập nhật: " + ex.getMessage(), UITheme.DANGER_COLOR);
					UITheme.showError(this, "Không thể cập nhật thông tin:\n" + ex.getMessage());
				});
			}
		}).start();
	}

	// =========================================================================
	// TIỆN ÍCH NỘI BỘ
	// =========================================================================

	private void setActionButtonsEnabled(boolean enabled) {
		btnAddClerk.setEnabled(enabled);
		btnAddLibrarian.setEnabled(enabled);
		btnUpdateContact.setEnabled(enabled);
	}

	private String getSelectedRoleFilter() {
		int idx = cboRoleFilter != null ? cboRoleFilter.getSelectedIndex() : 0;
		return switch (idx) {
			case 1 -> "clerk";
			case 2 -> "librarian";
			default -> "all";
		};
	}

	private List<StaffItem> filterOnlineCache(String roleFilter, String keyword) {
		String kw = keyword != null ? keyword.toLowerCase() : "";
		List<StaffItem> filtered = new ArrayList<>();
		for (StaffItem item : onlineStaffCache) {
			if (!"all".equals(roleFilter) && !item.role().equalsIgnoreCase(roleFilter)) {
				continue;
			}
			if (!kw.isEmpty() && !item.userName().toLowerCase().contains(kw)
					&& !item.name().toLowerCase().contains(kw)) {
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

	private void renderStaffTable(List<StaffItem> items) {
		modelStaff.setRowCount(0);
		displayedStaff = new ArrayList<>(items);
		NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
		for (StaffItem item : items) {
			String locationLabel = "clerk".equalsIgnoreCase(item.role())
					? "Quầy #" + item.deskOrOfficeNo()
					: "Phòng #" + item.deskOrOfficeNo();
			modelStaff.addRow(new Object[] {
					item.id(),
					UITheme.safeText(item.name(), "-"),
					item.userName(),
					formatRole(item.role()),
					nf.format((long) item.salary()),
					locationLabel,
					UITheme.safeText(item.address(), "-"),
					UITheme.safeText(item.phoneNo(), "-")
			});
		}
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
