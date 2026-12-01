package lms.screen.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import lms.person.Person;

/**
 * Form hồ sơ cá nhân dùng chung cho mọi vai trò (Borrower, Clerk, Librarian, Administrator).
 * Chỉ khác nhau ở nhãn mã, dòng thông tin riêng (nếu có) và cách lưu dữ liệu.
 */
public final class ProfileFormPanel extends JPanel {
	private static final long serialVersionUID = 1L;
	private static final Font FONT_VALUE = new Font(UITheme.FONT_FAMILY, Font.BOLD, 14);

	/** Dữ liệu hiển thị ban đầu của form. extraLabel = null nếu vai trò không có dòng thông tin riêng. */
	public record Info(String idLabel, int id, String name, String extraLabel, String extraValue,
			String userName, String address, String phoneNo) {
	}

	/** Lưu thông tin liên hệ xuống DB (chạy trên luồng nền). */
	@FunctionalInterface
	public interface Saver {
		void save(String userName, String address, String phoneNo) throws SQLException;
	}

	/** Cập nhật đối tượng trong bộ nhớ sau khi lưu thành công (chạy trên luồng giao diện). */
	@FunctionalInterface
	public interface Applier {
		void apply(String userName, String address, String phoneNo);
	}

	private final boolean demoMode;
	private final transient Saver saver;
	private final transient Applier applier;
	private final transient StatusListener onStatus;
	private final transient Runnable onProfileUpdated;

	private JTextField txtProfileUsername;
	private JTextField txtProfileAddress;
	private JTextField txtProfilePhone;
	private JButton btnSaveProfile;
	private int row;

	public ProfileFormPanel(Info info, boolean demoMode, Saver saver, Applier applier,
			StatusListener onStatus, Runnable onProfileUpdated) {
		this.demoMode = demoMode;
		this.saver = saver;
		this.applier = applier;
		this.onStatus = onStatus;
		this.onProfileUpdated = onProfileUpdated;

		setLayout(new BorderLayout());
		setOpaque(false);
		initUI(info);
	}

	/**
	 * Tạo form cho đối tượng kế thừa Person (Borrower, Clerk, Librarian): lưu qua updateContactInfo.
	 */
	public static ProfileFormPanel forPerson(Person person, String idLabel, String extraLabel, String extraValue,
			boolean demoMode, StatusListener onStatus, Runnable onProfileUpdated) {
		Info info = new Info(idLabel, person.getId(), person.getName(), extraLabel, extraValue,
				person.getUserName(), person.getAddress(), person.getPhoneNo());
		return new ProfileFormPanel(info, demoMode, person::updateContactInfo, (u, a, p) -> {
			person.setUserName(u);
			person.setAddress(a);
			person.setPhoneNo(p);
		}, onStatus, onProfileUpdated);
	}

	private void initUI(Info info) {
		JPanel pnlFormCard = UITheme.createWhiteCardPanel(new GridBagLayout());
		pnlFormCard.setBorder(new EmptyBorder(24, 28, 24, 28));

		addValueRow(pnlFormCard, info.idLabel(), "#" + info.id(), UITheme.PRIMARY_COLOR);
		addValueRow(pnlFormCard, "Họ và tên:", UITheme.safeText(info.name(), "-"), UITheme.TEXT_PRIMARY);
		if (info.extraLabel() != null) {
			addValueRow(pnlFormCard, info.extraLabel(), info.extraValue(), UITheme.TEXT_PRIMARY);
		}
		txtProfileUsername = UITheme.createStyledTextField(info.userName(), "Nhập tên đăng nhập...");
		addRow(pnlFormCard, "Tên đăng nhập:", txtProfileUsername);
		txtProfileAddress = UITheme.createStyledTextField(info.address(), "Nhập địa chỉ liên hệ...");
		addRow(pnlFormCard, "Địa chỉ:", txtProfileAddress);
		txtProfilePhone = UITheme.createStyledTextField(info.phoneNo(), "Nhập số điện thoại...");
		addRow(pnlFormCard, "Số điện thoại:", txtProfilePhone);

		btnSaveProfile = UITheme.createPrimaryButton("Lưu thay đổi");
		btnSaveProfile.setPreferredSize(new Dimension(150, 38));
		btnSaveProfile.addActionListener(e -> saveProfileAction());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 1;
		gbc.gridy = row;
		gbc.anchor = GridBagConstraints.EAST;
		gbc.insets = new Insets(16, 8, 4, 8);
		pnlFormCard.add(btnSaveProfile, gbc);

		add(pnlFormCard, BorderLayout.NORTH);
	}

	/** Thêm một dòng "nhãn + giá trị chỉ đọc". */
	private void addValueRow(JPanel pnl, String label, String value, Color color) {
		JLabel lblValue = new JLabel(value);
		lblValue.setFont(FONT_VALUE);
		lblValue.setForeground(color);
		addRow(pnl, label, lblValue);
	}

	/** Thêm một dòng "nhãn + component" vào lưới GridBag. */
	private void addRow(JPanel pnl, String label, Component field) {
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(8, 8, 8, 8);
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.gridy = row++;

		gbc.gridx = 0;
		gbc.weightx = 0.0;
		pnl.add(UITheme.createFormLabel(label), gbc);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		pnl.add(field, gbc);
	}

	private void saveProfileAction() {
		String newUsername = txtProfileUsername.getText().trim();
		String newAddress = txtProfileAddress.getText().trim();
		String newPhone = txtProfilePhone.getText().trim();

		if (newUsername.isEmpty() || newAddress.isEmpty() || newPhone.isEmpty()) {
			UITheme.showWarning(this, "Tên đăng nhập, địa chỉ và số điện thoại không được để trống!");
			return;
		}
		if (!UITheme.isValidPhone(newPhone)) {
			UITheme.showWarning(this, "Số điện thoại không hợp lệ (chỉ gồm số, 8-15 ký tự)!");
			txtProfilePhone.requestFocusInWindow();
			return;
		}

		btnSaveProfile.setEnabled(false);
		onStatus.onStatusUpdate("Đang cập nhật thông tin cá nhân...", UITheme.PRIMARY_COLOR);

		Async.run(() -> {
			if (!demoMode) {
				saver.save(newUsername, newAddress, newPhone);
			}
		}, () -> {
			applier.apply(newUsername, newAddress, newPhone);

			btnSaveProfile.setEnabled(true);
			onStatus.onStatusUpdate("Cập nhật hồ sơ thành công!", UITheme.SUCCESS_COLOR);
			onProfileUpdated.run();
			UITheme.showInfo(this, "Đã lưu thông tin hồ sơ cá nhân!");
		}, ex -> {
			btnSaveProfile.setEnabled(true);
			onStatus.onStatusUpdate("Lỗi cập nhật hồ sơ: " + ex.getMessage(), UITheme.DANGER_COLOR);
			UITheme.showError(this, "Không thể cập nhật hồ sơ:\n" + ex.getMessage());
		});
	}
}
