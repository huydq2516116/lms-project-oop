package lms.screen;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;

import lms.screen.util.AppImages;
import lms.screen.util.StatusListener;
import lms.screen.util.UITheme;

/**
 * Khung màn hình chính dùng chung cho mọi vai trò (Borrower, Clerk, Librarian, Administrator).
 * Dựng sẵn Sidebar, Header, StatusBar và CardLayout; lớp con chỉ khai báo danh sách mục menu + panel.
 */
abstract class RoleFrame extends JFrame implements StatusListener {
	private static final long serialVersionUID = 1L;

	/** Một mục menu: nút ở Sidebar, tiêu đề Header và panel hiển thị tương ứng. */
	protected record NavItem(String label, String title, String subtitle, JComponent panel) {
	}

	private static final String STYLE_NAV_ACTIVE =
			"arc: 10; background: #007ACC; foreground: #FFFFFF; borderWidth: 0; margin: 8,14,8,14";
	private static final String STYLE_NAV_IDLE =
			"arc: 10; background: #F8FAFC; foreground: #334155; borderWidth: 0; hoverBackground: #E2E8F0; margin: 8,14,8,14";
	private static final String STYLE_LOGOUT =
			"arc: 10; background: #FEE2E2; foreground: #B91C1C; borderWidth: 0; hoverBackground: #FECACA";

	protected final boolean demoMode;

	private final List<NavItem> navItems = new ArrayList<>();
	private final List<JButton> navButtons = new ArrayList<>();

	private CardLayout cardLayout;
	private JPanel pnlCards;
	private JLabel lblHeaderTitle;
	private JLabel lblHeaderSubtitle;
	private JLabel lblStatusBar;
	private JLabel lblStatusHint;
	private JLabel lblSidebarUserName;

	protected RoleFrame(boolean demoMode) {
		FlatLightLaf.setup();
		this.demoMode = demoMode;
		AppImages.applyWindowIcon(this);
	}

	// =========================================================================
	// LỚP CON CUNG CẤP
	// =========================================================================

	/** Tên hiển thị ở Sidebar (đọc lại mỗi khi hồ sơ được cập nhật). */
	protected abstract String getDisplayName();

	/** Dòng gợi ý phiên đăng nhập ở StatusBar khi chạy online (ở chế độ demo sẽ tự hiện "Demo Offline"). */
	protected abstract String getSessionHint();

	/** Tải lại dữ liệu của tất cả panel (nút "Đồng bộ dữ liệu" và lần mở đầu tiên). */
	protected abstract void loadAllDataAsync();

	/**
	 * Dựng và hiển thị cửa sổ. Lớp con gọi một lần ở cuối constructor, sau khi đã tạo xong các panel.
	 *
	 * @param windowTitle     tiêu đề cửa sổ
	 * @param roleLine        dòng vai trò dưới tên ở Sidebar, ví dụ "Thủ thư (ID: #3)"
	 * @param fullName        họ tên dùng để lấy chữ cái avatar
	 * @param initialsFallback chữ cái avatar khi chưa có tên
	 * @param items           các mục menu; mục đầu tiên là màn hình mở ra ban đầu
	 */
	protected final void buildShell(String windowTitle, String roleLine, String fullName,
			String initialsFallback, List<NavItem> items) {
		setTitle(windowTitle);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setSize(1120, 720);
		setMinimumSize(new Dimension(920, 600));
		setLocationRelativeTo(null);

		navItems.addAll(items);

		JPanel pnlRoot = new JPanel(new BorderLayout());
		pnlRoot.setBackground(UITheme.CONTENT_BG);
		pnlRoot.add(createSidebarPanel(roleLine, fullName, initialsFallback), BorderLayout.WEST);

		JPanel pnlMain = new JPanel(new BorderLayout());
		pnlMain.setBackground(UITheme.CONTENT_BG);
		pnlMain.add(createHeaderPanel(), BorderLayout.NORTH);

		cardLayout = new CardLayout();
		pnlCards = new JPanel(cardLayout);
		pnlCards.setBackground(UITheme.CONTENT_BG);
		pnlCards.setBorder(new EmptyBorder(16, 22, 16, 22));
		for (int i = 0; i < navItems.size(); i++) {
			pnlCards.add(navItems.get(i).panel(), String.valueOf(i));
		}
		pnlMain.add(pnlCards, BorderLayout.CENTER);
		pnlMain.add(createStatusBar(), BorderLayout.SOUTH);

		pnlRoot.add(pnlMain, BorderLayout.CENTER);
		setContentPane(pnlRoot);

		switchCard(0);
		loadAllDataAsync();
		setVisible(true);
	}

	// =========================================================================
	// DỰNG GIAO DIỆN
	// =========================================================================

	/** Sidebar: thương hiệu, thẻ người dùng, menu chức năng và nút Đăng xuất. */
	private JPanel createSidebarPanel(String roleLine, String fullName, String initialsFallback) {
		JPanel pnlSidebar = new JPanel(new BorderLayout());
		pnlSidebar.setPreferredSize(new Dimension(245, 0));
		pnlSidebar.setBackground(UITheme.SIDEBAR_BG);
		pnlSidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UITheme.BORDER_COLOR));

		// --- Phần trên: Brand + Thẻ User ---
		JPanel pnlTop = new JPanel();
		pnlTop.setLayout(new BoxLayout(pnlTop, BoxLayout.Y_AXIS));
		pnlTop.setOpaque(false);
		pnlTop.setBorder(new EmptyBorder(20, 16, 16, 16));

		JLabel lblBrand = new JLabel("LMS LIBRARY");
		lblBrand.setFont(UITheme.FONT_BRAND);
		lblBrand.setForeground(UITheme.PRIMARY_COLOR);
		lblBrand.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel lblBrandSub = new JLabel("Hệ Thống Quản Lý Thư Viện");
		lblBrandSub.setFont(UITheme.FONT_SUB_SMALL);
		lblBrandSub.setForeground(UITheme.TEXT_MUTED);
		lblBrandSub.setAlignmentX(Component.LEFT_ALIGNMENT);

		pnlTop.add(lblBrand);
		pnlTop.add(Box.createVerticalStrut(2));
		pnlTop.add(lblBrandSub);
		pnlTop.add(Box.createVerticalStrut(18));
		pnlTop.add(createUserCard(roleLine, fullName, initialsFallback));
		pnlSidebar.add(pnlTop, BorderLayout.NORTH);

		// --- Phần giữa: Danh sách nút Menu ---
		JPanel pnlMenu = new JPanel();
		pnlMenu.setLayout(new BoxLayout(pnlMenu, BoxLayout.Y_AXIS));
		pnlMenu.setOpaque(false);
		pnlMenu.setBorder(new EmptyBorder(4, 12, 12, 12));

		for (int i = 0; i < navItems.size(); i++) {
			int index = i;
			JButton btn = createNavButton(navItems.get(i).label());
			btn.addActionListener(e -> switchCard(index));
			navButtons.add(btn);
			if (i > 0) {
				pnlMenu.add(Box.createVerticalStrut(6));
			}
			pnlMenu.add(btn);
		}
		pnlSidebar.add(pnlMenu, BorderLayout.CENTER);

		// --- Phần dưới: Nút Đăng xuất ---
		JPanel pnlBottom = new JPanel(new BorderLayout());
		pnlBottom.setOpaque(false);
		pnlBottom.setBorder(new EmptyBorder(12, 12, 18, 12));

		JButton btnLogout = new JButton("Đăng xuất");
		btnLogout.setFont(UITheme.FONT_BOLD);
		btnLogout.setPreferredSize(new Dimension(0, 38));
		btnLogout.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btnLogout.putClientProperty(FlatClientProperties.STYLE, STYLE_LOGOUT);
		btnLogout.addActionListener(e -> logoutAction());

		pnlBottom.add(btnLogout, BorderLayout.CENTER);
		pnlSidebar.add(pnlBottom, BorderLayout.SOUTH);
		return pnlSidebar;
	}

	/** Thẻ hiển thị người dùng đang đăng nhập (avatar + tên + vai trò). */
	private JPanel createUserCard(String roleLine, String fullName, String initialsFallback) {
		JPanel pnlUserCard = new JPanel(new BorderLayout(10, 0));
		pnlUserCard.setBackground(UITheme.CARD_BG);
		pnlUserCard.setBorder(new EmptyBorder(12, 12, 12, 12));
		pnlUserCard.putClientProperty(FlatClientProperties.STYLE, "arc: 12; border: 1,1,1,1,#E2E8F0");
		pnlUserCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
		pnlUserCard.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel lblAvatar = new JLabel(getInitials(fullName, initialsFallback), SwingConstants.CENTER);
		lblAvatar.setPreferredSize(new Dimension(38, 38));
		lblAvatar.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));
		lblAvatar.setForeground(Color.WHITE);
		lblAvatar.setOpaque(true);
		lblAvatar.setBackground(UITheme.PRIMARY_COLOR);
		lblAvatar.putClientProperty(FlatClientProperties.STYLE, "arc: 999");

		lblSidebarUserName = new JLabel(getDisplayName());
		lblSidebarUserName.setFont(UITheme.FONT_BOLD);
		lblSidebarUserName.setForeground(UITheme.TEXT_PRIMARY);

		JLabel lblRole = new JLabel(roleLine);
		lblRole.setFont(UITheme.FONT_SUB_SMALL);
		lblRole.setForeground(UITheme.TEXT_MUTED);

		JPanel pnlUserText = new JPanel(new GridLayout(2, 1, 0, 2));
		pnlUserText.setOpaque(false);
		pnlUserText.add(lblSidebarUserName);
		pnlUserText.add(lblRole);

		pnlUserCard.add(lblAvatar, BorderLayout.WEST);
		pnlUserCard.add(pnlUserText, BorderLayout.CENTER);
		return pnlUserCard;
	}

	private JButton createNavButton(String text) {
		JButton btn = new JButton(text);
		btn.setHorizontalAlignment(SwingConstants.LEFT);
		btn.setPreferredSize(new Dimension(220, 40));
		btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btn.setAlignmentX(Component.LEFT_ALIGNMENT);
		styleNavButton(btn, false);
		return btn;
	}

	private void styleNavButton(JButton btn, boolean active) {
		btn.setFont(active ? UITheme.FONT_NAV_ACTIVE : UITheme.FONT_NAV);
		btn.putClientProperty(FlatClientProperties.STYLE, active ? STYLE_NAV_ACTIVE : STYLE_NAV_IDLE);
	}

	/** Header của trang nội dung: tiêu đề, phụ đề và nút đồng bộ. */
	private JPanel createHeaderPanel() {
		JPanel pnlHeader = new JPanel(new BorderLayout());
		pnlHeader.setBackground(UITheme.CARD_BG);
		pnlHeader.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
				new EmptyBorder(16, 22, 16, 22)));

		lblHeaderTitle = new JLabel();
		lblHeaderTitle.setFont(UITheme.FONT_TITLE);
		lblHeaderTitle.setForeground(UITheme.TEXT_PRIMARY);

		lblHeaderSubtitle = new JLabel();
		lblHeaderSubtitle.setFont(UITheme.FONT_REGULAR);
		lblHeaderSubtitle.setForeground(UITheme.TEXT_MUTED);

		JPanel pnlTitleGroup = new JPanel(new GridLayout(2, 1, 0, 3));
		pnlTitleGroup.setOpaque(false);
		pnlTitleGroup.add(lblHeaderTitle);
		pnlTitleGroup.add(lblHeaderSubtitle);

		JButton btnSyncAll = UITheme.createSecondaryButton("Đồng bộ dữ liệu");
		btnSyncAll.addActionListener(e -> loadAllDataAsync());

		pnlHeader.add(pnlTitleGroup, BorderLayout.WEST);
		pnlHeader.add(btnSyncAll, BorderLayout.EAST);
		return pnlHeader;
	}

	/** Thanh trạng thái dưới cùng của cửa sổ. */
	private JPanel createStatusBar() {
		JPanel pnlStatus = new JPanel(new BorderLayout());
		pnlStatus.setBackground(UITheme.CARD_BG);
		pnlStatus.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
				new EmptyBorder(6, 22, 6, 22)));

		lblStatusBar = new JLabel("Sẵn sàng");
		lblStatusBar.setFont(UITheme.FONT_STATUS);
		lblStatusBar.setForeground(UITheme.TEXT_MUTED);

		lblStatusHint = new JLabel(getSessionHintText());
		lblStatusHint.setFont(UITheme.FONT_STATUS);
		lblStatusHint.setForeground(UITheme.TEXT_MUTED);

		pnlStatus.add(lblStatusBar, BorderLayout.WEST);
		pnlStatus.add(lblStatusHint, BorderLayout.EAST);
		return pnlStatus;
	}

	// =========================================================================
	// HÀNH VI CHUNG
	// =========================================================================

	private void switchCard(int index) {
		NavItem item = navItems.get(index);
		cardLayout.show(pnlCards, String.valueOf(index));
		lblHeaderTitle.setText(item.title());
		lblHeaderSubtitle.setText(item.subtitle());
		for (int i = 0; i < navButtons.size(); i++) {
			styleNavButton(navButtons.get(i), i == index);
		}
	}

	private void logoutAction() {
		int confirm = JOptionPane.showConfirmDialog(
				this,
				"Bạn có chắc chắn muốn đăng xuất khỏi hệ thống?",
				"Xác nhận đăng xuất",
				JOptionPane.YES_NO_OPTION,
				JOptionPane.QUESTION_MESSAGE);

		if (confirm == JOptionPane.YES_OPTION) {
			dispose();
			new LoginScreen();
		}
	}

	private String getSessionHintText() {
		return demoMode ? "Chế độ: Demo Offline" : getSessionHint();
	}

	private static String getInitials(String name, String fallback) {
		if (name == null || name.isBlank()) {
			return fallback;
		}
		String[] parts = name.trim().split("\\s+");
		return parts[parts.length - 1].substring(0, 1).toUpperCase();
	}

	// =========================================================================
	// CALLBACK CHUNG CỦA CÁC *ViewListener
	// =========================================================================

	@Override
	public void onStatusUpdate(String message, Color color) {
		lblStatusBar.setForeground(color);
		lblStatusBar.setText(message);
	}

	public void onProfileUpdated() {
		lblSidebarUserName.setText(getDisplayName());
		lblStatusHint.setText(getSessionHintText());
	}
}
