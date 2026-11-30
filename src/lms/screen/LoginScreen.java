package lms.screen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;

import lms.database.DatabaseOperations;
import lms.database.DatabaseOperations.ClerkInfo;
import lms.database.DatabaseOperations.LibrarianInfo;
import lms.database.DatabaseOperations.PasswordRole;
import lms.database.DatabaseOperations.PersonInfo;
import lms.person.Borrower;
import lms.person.Clerk;
import lms.person.Librarian;
import lms.screen.admin.AdminInfo;
import lms.screen.util.AppImages;
import lms.screen.util.Async;
import lms.screen.util.UITheme;

/**
 * Màn hình đăng nhập hệ thống LMS (Library Management System).
 * Tuân thủ quy tắc phát triển Java Swing + FlatLaf của dự án.
 */
public final class LoginScreen extends JFrame {
	private static final long serialVersionUID = 3908597196893209836L;

	/** Các vai trò có hồ sơ chi tiết cần tra cứu sau khi xác thực. */
	private static final Set<String> KNOWN_ROLES = Set.of("borrower", "clerk", "librarian", "admin");

	// Component định danh theo tiền tố chuẩn (txt, lbl, btn, pnl)
	private JTextField txtUsername;
	private JPasswordField txtPassword;
	private JLabel lblResult;
	private JButton btnLogin;

	public LoginScreen() {
		// 1. Khởi tạo theme FlatLaf Light trước khi vẽ giao diện
		FlatLightLaf.setup();

		// 2. Cấu hình JFrame cơ bản
		setTitle("LMS - Đăng Nhập Hệ Thống");
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setSize(420, 360);
		setMinimumSize(new Dimension(380, 320));
		AppImages.applyWindowIcon(this);
		setLocationRelativeTo(null); // Canh giữa màn hình máy tính

		// 3. Khởi tạo các vùng giao diện
		initUI();

		// 4. Xử lý sự kiện nhấn Enter: chuyển focus hoặc kích hoạt đăng nhập
		KeyAdapter enterKeyListener = new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					if (e.getSource() == txtUsername) {
						if (txtPassword.getPassword().length == 0) {
							txtPassword.requestFocusInWindow();
						} else {
							loginButtonPressed();
						}
					} else {
						loginButtonPressed();
					}
				}
			}
		};
		txtUsername.addKeyListener(enterKeyListener);
		txtPassword.addKeyListener(enterKeyListener);

		setVisible(true);
	}

	/**
	 * Khởi tạo cấu trúc các vùng giao diện chính (Header, Body form, Nút thao tác)
	 */
	private void initUI() {
		JPanel pnlRoot = new JPanel(new BorderLayout());
		pnlRoot.setBorder(new EmptyBorder(25, 30, 25, 30));

		// Khu vực Header: Tiêu đề & phụ đề
		pnlRoot.add(createHeaderPanel(), BorderLayout.NORTH);

		// Khu vực Form: Nhập Username, Password và hiển thị thông báo lỗi
		pnlRoot.add(createFormPanel(), BorderLayout.CENTER);

		// Khu vực Nút chức năng (Login button)
		pnlRoot.add(createActionPanel(), BorderLayout.SOUTH);

		setContentPane(pnlRoot);
	}

	/**
	 * Khu vực Header
	 */
	private JPanel createHeaderPanel() {
		JPanel pnlHeader = new JPanel(new BorderLayout());
		pnlHeader.setBorder(new EmptyBorder(0, 0, 15, 0));

		JLabel lblTitle = new JLabel("ĐĂNG NHẬP", SwingConstants.CENTER);
		lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));

		JLabel lblSubtitle = new JLabel("Hệ Thống Quản Lý Thư Viện", SwingConstants.CENTER);
		lblSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
		lblSubtitle.setForeground(new Color(110, 110, 110));

		pnlHeader.add(lblTitle, BorderLayout.NORTH);
		pnlHeader.add(lblSubtitle, BorderLayout.SOUTH);
		return pnlHeader;
	}

	/**
	 * Khu vực Form nhập liệu (dùng GridBagLayout để căn chỉnh chuẩn & co giãn tốt)
	 */
	private JPanel createFormPanel() {
		JPanel pnlForm = new JPanel(new GridBagLayout());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(6, 4, 6, 4);
		gbc.fill = GridBagConstraints.HORIZONTAL;

		// --- Hàng 1: Username Label ---
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.weightx = 0.0;
		JLabel lblUsername = new JLabel("Tên đăng nhập:");
		lblUsername.setFont(new Font("Segoe UI", Font.PLAIN, 13));
		pnlForm.add(lblUsername, gbc);

		// --- Hàng 1: Username Input ---
		gbc.gridx = 1;
		gbc.gridy = 0;
		gbc.weightx = 1.0;
		txtUsername = new JTextField(20);
		txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập username...");
		txtUsername.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
		txtUsername.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
		pnlForm.add(txtUsername, gbc);

		// --- Hàng 2: Password Label ---
		gbc.gridx = 0;
		gbc.gridy = 1;
		gbc.weightx = 0.0;
		JLabel lblPassword = new JLabel("Mật khẩu:");
		lblPassword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
		pnlForm.add(lblPassword, gbc);

		// --- Hàng 2: Password Input ---
		gbc.gridx = 1;
		gbc.gridy = 1;
		gbc.weightx = 1.0;
		txtPassword = new JPasswordField(20);
		txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
		txtPassword.putClientProperty(FlatClientProperties.STYLE, "arc: 8; showRevealButton: true");
		pnlForm.add(txtPassword, gbc);

		// --- Hàng 3: Label thông báo trạng thái/lỗi ---
		gbc.gridx = 0;
		gbc.gridy = 2;
		gbc.gridwidth = 2;
		lblResult = new JLabel(" ", SwingConstants.CENTER);
		lblResult.setFont(new Font("Segoe UI", Font.PLAIN, 12));
		pnlForm.add(lblResult, gbc);

		return pnlForm;
	}

	/**
	 * Khu vực Button đăng nhập
	 */
	private JPanel createActionPanel() {
		JPanel pnlAction = new JPanel(new BorderLayout());
		pnlAction.setBorder(new EmptyBorder(5, 0, 0, 0));

		btnLogin = new JButton("Đăng nhập");
		btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));
		btnLogin.setPreferredSize(new Dimension(0, 38));
		btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));

		// Bo góc và làm nổi bật nút đăng nhập theo phong cách FlatLaf
		btnLogin.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
		btnLogin.putClientProperty(FlatClientProperties.STYLE, "arc: 10; background: #007ACC; foreground: #FFFFFF;");

		btnLogin.addActionListener((ActionEvent e) -> loginButtonPressed());

		pnlAction.add(btnLogin, BorderLayout.CENTER);
		return pnlAction;
	}

	/** Kết quả xác thực thành công: vai trò gốc và các bản ghi chi tiết đã tra cứu (có thể null). */
	private record LoginResult(String role, PersonInfo person, ClerkInfo clerk, LibrarianInfo librarian) {
	}

	/**
	 * Xử lý sự kiện đăng nhập: kiểm tra đầu vào, xác thực ở luồng nền rồi mở dashboard theo vai trò
	 */
	private void loginButtonPressed() {
		String username = txtUsername.getText().trim();
		String password = new String(txtPassword.getPassword());

		if (username.isEmpty() || password.isEmpty()) {
			showError("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!");
			return;
		}

		setLoadingState(true);
		// Truy vấn ở luồng riêng để không làm đơ giao diện
		Async.call(() -> authenticate(username, password), result -> {
			setLoadingState(false);
			if (result == null) {
				showError("Tên đăng nhập hoặc mật khẩu không chính xác!");
				return;
			}
			lblResult.setForeground(new Color(40, 167, 69));
			lblResult.setText("Đăng nhập thành công! Vai trò: " + result.role());
			openDashboard(result, username, password);
		}, ex -> {
			setLoadingState(false);
			showError("Lỗi kết nối cơ sở dữ liệu: " + ex.getMessage());
			System.getLogger(LoginScreen.class.getName()).log(System.Logger.Level.ERROR, "Lỗi đăng nhập", ex);
		});
	}

	/**
	 * Xác thực tài khoản và tra cứu thông tin chi tiết theo vai trò (chạy ở luồng nền).
	 *
	 * @return thông tin đăng nhập, hoặc null nếu tài khoản không tồn tại / sai mật khẩu
	 */
	private LoginResult authenticate(String username, String password) throws SQLException {
		PasswordRole stored = DatabaseOperations.getPasswordByUserName(username);
		if (stored == null || !password.equals(stored.password())) {
			return null;
		}

		String roleLower = stored.role() != null ? stored.role().toLowerCase() : "";
		PersonInfo person = KNOWN_ROLES.contains(roleLower) ? DatabaseOperations.getPersonInfo(username) : null;
		ClerkInfo clerk = ("clerk".equals(roleLower) && person != null)
				? DatabaseOperations.getClerkInfo(person.id())
				: null;
		LibrarianInfo librarian = ("librarian".equals(roleLower) && person != null)
				? DatabaseOperations.getLibrarianInfo(person.id())
				: null;
		return new LoginResult(stored.role(), person, clerk, librarian);
	}

	/**
	 * Đóng màn hình đăng nhập và mở dashboard tương ứng với vai trò
	 */
	private void openDashboard(LoginResult result, String username, String password) {
		String role = result.role() != null ? result.role().toLowerCase() : "";
		switch (role) {
			case "borrower" -> {
				dispose();
				new BorrowerScreen(createBorrower(result.person(), username, password));
			}
			case "clerk" -> {
				dispose();
				new ClerkScreen(createClerk(result, username, password));
			}
			case "librarian" -> {
				dispose();
				new LibrarianScreen(createLibrarian(result, username, password));
			}
			case "admin" -> {
				dispose();
				new AdministratorScreen(createAdmin(result.person(), username));
			}
			default -> showError("Vai trò không hợp lệ: " + result.role());
		}
	}

	// Nếu không tra cứu được hồ sơ chi tiết thì dùng bản ghi tối thiểu (id = 0) để vẫn vào được màn hình

	private static Borrower createBorrower(PersonInfo p, String username, String password) {
		return p != null
				? new Borrower(p.id(), p.userName(), password, p.name(), p.address(), p.phoneNo())
				: new Borrower(0, username, password, username, "", "");
	}

	private static Clerk createClerk(LoginResult r, String username, String password) {
		PersonInfo p = r.person();
		double salary = r.clerk() != null ? r.clerk().salary() : 0.0;
		int deskNo = r.clerk() != null ? r.clerk().deskNo() : 1;
		return p != null
				? new Clerk(p.id(), deskNo, p.userName(), password, p.name(), p.address(), p.phoneNo(), salary)
				: new Clerk(0, deskNo, username, password, username, "", "", salary);
	}

	private static Librarian createLibrarian(LoginResult r, String username, String password) {
		PersonInfo p = r.person();
		double salary = r.librarian() != null ? r.librarian().salary() : 0.0;
		int officeNo = r.librarian() != null ? r.librarian().officeNo() : 1;
		return p != null
				? new Librarian(p.id(), officeNo, p.userName(), password, p.name(), p.address(), p.phoneNo(), salary)
				: new Librarian(0, officeNo, username, password, username, "", "", salary);
	}

	private static AdminInfo createAdmin(PersonInfo p, String username) {
		return p != null
				? new AdminInfo(p.id(), p.userName(), p.name(), p.address(), p.phoneNo(), p.role())
				: new AdminInfo(0, username, username, "", "", "admin");
	}

	/**
	 * Hiển thị thông báo lỗi màu đỏ
	 */
	private void showError(String message) {
		lblResult.setForeground(UITheme.DANGER_COLOR);
		lblResult.setText(message);
	}

	/**
	 * Khóa/mở nút và thông báo trạng thái đang tải
	 */
	private void setLoadingState(boolean isLoading) {
		btnLogin.setEnabled(!isLoading);
		txtUsername.setEnabled(!isLoading);
		txtPassword.setEnabled(!isLoading);

		if (isLoading) {
			lblResult.setForeground(UITheme.PRIMARY_COLOR);
			lblResult.setText("Đang xác thực thông tin...");
		}
	}
}
