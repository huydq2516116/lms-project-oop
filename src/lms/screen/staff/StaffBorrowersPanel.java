package lms.screen.staff;

import java.awt.Dimension;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;

import lms.person.Staff;
import lms.screen.util.AutoSuggest;
import lms.screen.util.ServiceCall;
import lms.screen.util.TablePanel;
import lms.screen.util.TextSearch;
import lms.screen.util.UITheme;

/**
 * Panel quản lý độc giả: tìm kiếm, thêm mới và cập nhật thông tin liên hệ.
 * Dùng chung cho Clerk và Librarian vì nghiệp vụ nằm ở lớp cha {@link Staff}.
 * Mỗi dòng của bảng là một mảng {ID, họ tên, username, địa chỉ, số điện thoại}.
 * Tìm kiếm không phân biệt hoa/thường và dấu tiếng Việt, có gợi ý tên / username khi gõ.
 */
public final class StaffBorrowersPanel extends TablePanel<Object[]> {
	private static final long serialVersionUID = 1L;

	private final transient Staff staff;
	private final boolean demoMode;
	private final transient StaffMockData mockData;

	/** Danh sách độc giả ở lần tải gần nhất, dùng để gợi ý. */
	private transient volatile List<Object[]> borrowerCache = List.of();

	private final JTextField txtSearchBorrower =
			UITheme.createStyledTextField("", "Tìm kiếm theo tên, username hoặc ID...");
	private final JButton btnUpdateBorrower = UITheme.createSecondaryButton("Cập nhật thông tin");
	private final JButton btnAddBorrower = UITheme.createPrimaryButton("Thêm độc giả mới");

	public StaffBorrowersPanel(Staff staff, boolean demoMode, StaffMockData mockData, StaffViewListener listener) {
		super(new String[] { "ID", "Họ tên", "Username", "Địa chỉ", "Số điện thoại" }, listener);
		this.staff = staff;
		this.demoMode = demoMode;
		this.mockData = mockData;

		table.getColumnModel().getColumn(0).setMaxWidth(70);
		table.getColumnModel().getColumn(1).setPreferredWidth(180);
		table.getColumnModel().getColumn(2).setPreferredWidth(130);

		txtSearchBorrower.addActionListener(e -> loadBorrowersAsync());
		AutoSuggest.install(txtSearchBorrower, this::suggestBorrowers, this::loadBorrowersAsync);

		JButton btnSearch = UITheme.createPrimaryButton("Tìm kiếm");
		btnSearch.setPreferredSize(new Dimension(105, 36));
		btnSearch.addActionListener(e -> loadBorrowersAsync());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(95, 36));
		btnRefresh.addActionListener(e -> {
			txtSearchBorrower.setText("");
			loadBorrowersAsync();
		});

		btnUpdateBorrower.setPreferredSize(new Dimension(160, 36));
		btnUpdateBorrower.addActionListener(e -> updateBorrowerAction());
		btnAddBorrower.setPreferredSize(new Dimension(165, 36));
		btnAddBorrower.addActionListener(e -> addBorrowerAction());

		layoutAsSearchPage(UITheme.createSearchCard(txtSearchBorrower, btnSearch, btnRefresh), null,
				UITheme.createActionBar(btnUpdateBorrower, btnAddBorrower));
	}

	// =========================================================================
	// TẢI DỮ LIỆU
	// =========================================================================

	public void loadBorrowersAsync() {
		String keyword = txtSearchBorrower.getText().trim();
		loadItems("độc giả", () -> {
			List<Object[]> all = demoMode ? mockData.getAllMockBorrowers() : staff.searchBorrowers("");
			borrowerCache = all;
			return all.stream().filter(row -> matches(row, keyword)).toList();
		}, null);
	}

	/** Khớp theo họ tên hoặc username (không phân biệt hoa/thường, dấu), hoặc đúng mã ID. */
	private static boolean matches(Object[] row, String keyword) {
		return TextSearch.matchesAny(keyword, textOf(row[1]), textOf(row[2]))
				|| textOf(row[0]).equals(keyword.trim());
	}

	private List<String> suggestBorrowers(String keyword) {
		return TextSearch.suggest(
				borrowerCache.stream().flatMap(row -> Stream.of(textOf(row[1]), textOf(row[2]))), keyword, 8);
	}

	// =========================================================================
	// XỬ LÝ SỰ KIỆN
	// =========================================================================

	private void addBorrowerAction() {
		JTextField txtUsername = UITheme.createStyledTextField("", "Tên đăng nhập");
		JTextField txtPassword = UITheme.createStyledTextField("", "Mật khẩu");
		JTextField txtName = UITheme.createStyledTextField("", "Họ và tên");
		JTextField txtAddress = UITheme.createStyledTextField("", "Địa chỉ");
		JTextField txtPhone = UITheme.createStyledTextField("", "Số điện thoại");

		if (!UITheme.showForm(this, "Thêm độc giả mới",
				"Tên đăng nhập:", txtUsername,
				"Mật khẩu:", txtPassword,
				"Họ và tên:", txtName,
				"Địa chỉ:", txtAddress,
				"Số điện thoại:", txtPhone)) {
			return;
		}

		String username = txtUsername.getText().trim();
		String password = txtPassword.getText().trim();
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

		ServiceCall.on(this, listener)
				.disabling(btnAddBorrower).busy("Đang thêm độc giả mới...")
				.success("Thêm độc giả thành công!")
				.successDialog("Đã thêm độc giả \"" + name + "\" thành công!")
				.then(this::loadBorrowersAsync)
				.failure("Lỗi thêm độc giả", "Không thể thêm độc giả")
				.run(() -> {
					if (demoMode) {
						mockData.addMockBorrower(name, username, address, phone);
					} else {
						staff.registerBorrower(username, password, name, address, phone);
					}
				});
	}

	private void updateBorrowerAction() {
		Object[] row = requireSelection("Vui lòng chọn một độc giả để cập nhật!");
		if (row == null) {
			return;
		}

		int borrowerId = (int) row[0];
		JLabel lblId = UITheme.createFormLabel("Mã độc giả: #" + borrowerId);
		lblId.setFont(UITheme.FONT_BOLD);
		lblId.setForeground(UITheme.PRIMARY_COLOR);
		JTextField txtUsername = UITheme.createStyledTextField(textOf(row[2]), "Nhập tên đăng nhập...");
		JTextField txtAddress = UITheme.createStyledTextField(textOf(row[3]), "Nhập địa chỉ...");
		JTextField txtPhone = UITheme.createStyledTextField(textOf(row[4]), "Nhập số điện thoại...");

		if (!UITheme.showForm(this, "Cập nhật thông tin độc giả",
				lblId, UITheme.createFormLabel("Họ tên: " + textOf(row[1])),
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
				.disabling(btnUpdateBorrower).busy("Đang cập nhật thông tin độc giả...")
				.success("Cập nhật thông tin thành công!")
				.successDialog("Đã cập nhật thông tin độc giả #" + borrowerId + ".")
				.then(this::loadBorrowersAsync)
				.failure("Lỗi cập nhật", "Không thể cập nhật thông tin")
				.run(() -> {
					if (demoMode) {
						mockData.updateMockBorrower(borrowerId, newUsername, newAddress, newPhone);
					} else {
						staff.updateBorrowerContact(borrowerId, newUsername, newAddress, newPhone);
					}
				});
	}

	@Override
	protected Object[] toRow(Object[] borrower) {
		return borrower;
	}

	private static String textOf(Object value) {
		return value != null ? value.toString() : "";
	}
}
