package lms.screen.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.LayoutManager;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * Tiện ích giao diện dùng chung (bảng màu, font chữ, factory component chuẩn FlatLaf).
 */
public final class UITheme {

	// Bảng màu đồng bộ với LoginScreen
	public static final Color PRIMARY_COLOR = new Color(0, 122, 204);
	public static final Color SIDEBAR_BG = new Color(248, 250, 252);
	public static final Color CONTENT_BG = new Color(243, 246, 250);
	public static final Color CARD_BG = Color.WHITE;
	public static final Color BORDER_COLOR = new Color(226, 232, 240);
	public static final Color TEXT_PRIMARY = new Color(30, 41, 59);
	public static final Color TEXT_MUTED = new Color(100, 116, 139);
	public static final Color SUCCESS_COLOR = new Color(34, 154, 72);
	public static final Color WARNING_COLOR = new Color(217, 119, 6);
	public static final Color DANGER_COLOR = new Color(220, 53, 69);

	// Style FlatLaf dùng chung cho thẻ trắng bo góc có viền nhẹ
	public static final String STYLE_CARD = "arc: 12; border: 1,1,1,1,#E2E8F0";

	// Font chữ chuẩn Segoe UI
	public static final String FONT_FAMILY = "Segoe UI";
	public static final Font FONT_REGULAR = new Font(FONT_FAMILY, Font.PLAIN, 13);
	public static final Font FONT_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
	public static final Font FONT_NAV = new Font(FONT_FAMILY, Font.PLAIN, 14);
	public static final Font FONT_NAV_ACTIVE = new Font(FONT_FAMILY, Font.BOLD, 14);
	public static final Font FONT_STATUS = new Font(FONT_FAMILY, Font.PLAIN, 12);
	public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 12);
	public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 20);
	public static final Font FONT_BRAND = new Font(FONT_FAMILY, Font.BOLD, 18);
	public static final Font FONT_STAT = new Font(FONT_FAMILY, Font.BOLD, 24);
	public static final Font FONT_SUB_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 11);

	private UITheme() {
	}

	/**
	 * Tạo thẻ thống kê gồm tiêu đề nhỏ và con số lớn (lblValue) tô màu accent
	 */
	public static JPanel createStatCard(String title, JLabel lblValue, Color accent) {
		JPanel pnlCard = createWhiteCardPanel(new BorderLayout(0, 4));
		pnlCard.setBorder(new EmptyBorder(14, 16, 14, 16));

		JLabel lblTitle = new JLabel(title);
		lblTitle.setFont(FONT_REGULAR);
		lblTitle.setForeground(TEXT_MUTED);

		lblValue.setFont(FONT_STAT);
		lblValue.setForeground(accent);

		pnlCard.add(lblTitle, BorderLayout.NORTH);
		pnlCard.add(lblValue, BorderLayout.CENTER);
		return pnlCard;
	}

	/**
	 * Thẻ thống kê có thêm dòng chú thích nhỏ (lblDetail) bên dưới con số
	 */
	public static JPanel createStatCard(String title, JLabel lblValue, JLabel lblDetail, Color accent) {
		JPanel pnlCard = createStatCard(title, lblValue, accent);
		lblDetail.setFont(FONT_SUB_SMALL);
		lblDetail.setForeground(TEXT_MUTED);
		pnlCard.add(lblDetail, BorderLayout.SOUTH);
		return pnlCard;
	}

	/**
	 * Tạo thẻ panel nền trắng bo góc có viền nhẹ chuẩn FlatLaf
	 */
	public static JPanel createWhiteCardPanel(LayoutManager layout) {
		JPanel pnl = new JPanel(layout);
		pnl.setBackground(CARD_BG);
		pnl.putClientProperty(FlatClientProperties.STYLE, STYLE_CARD);
		return pnl;
	}

	/**
	 * Tạo nút nhấn chính màu xanh chủ đạo
	 */
	public static JButton createPrimaryButton(String text) {
		JButton btn = new JButton(text);
		btn.setFont(FONT_BOLD);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
		btn.putClientProperty(FlatClientProperties.STYLE, "arc: 8; background: #007ACC; foreground: #FFFFFF;");
		return btn;
	}

	/**
	 * Tạo nút nhấn phụ nền xám nhạt
	 */
	public static JButton createSecondaryButton(String text) {
		JButton btn = new JButton(text);
		btn.setFont(FONT_REGULAR);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btn.putClientProperty(FlatClientProperties.STYLE,
				"arc: 8; background: #F1F5F9; foreground: #1E293B; borderWidth: 0; hoverBackground: #E2E8F0");
		return btn;
	}

	/**
	 * Tạo nút nhấn nguy hiểm (xóa / hủy) màu đỏ
	 */
	public static JButton createDangerButton(String text) {
		JButton btn = new JButton(text);
		btn.setFont(FONT_BOLD);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btn.putClientProperty(FlatClientProperties.STYLE,
				String.format("arc: 8; background: #%06X; foreground: #FFFFFF; borderWidth: 0",
						DANGER_COLOR.getRGB() & 0xFFFFFF));
		return btn;
	}

	/**
	 * Tạo ô chọn (JComboBox) bo góc có kích thước cố định
	 */
	public static JComboBox<String> createCombo(String[] items, int width, int height) {
		JComboBox<String> cbo = new JComboBox<>(items);
		cbo.setFont(FONT_REGULAR);
		cbo.setPreferredSize(new Dimension(width, height));
		cbo.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
		return cbo;
	}

	/**
	 * Tạo thanh chứa các nút thao tác căn phải dưới bảng
	 */
	public static JPanel createActionBar(JComponent... buttons) {
		return createActionBar(10, buttons);
	}

	/**
	 * Như {@link #createActionBar(JComponent...)} nhưng chỉnh được khoảng cách ngang giữa các nút
	 */
	public static JPanel createActionBar(int hgap, JComponent... buttons) {
		JPanel pnl = new JPanel(new FlowLayout(FlowLayout.RIGHT, hgap, 0));
		pnl.setOpaque(false);
		for (JComponent b : buttons) {
			pnl.add(b);
		}
		return pnl;
	}

	/**
	 * Tạo thẻ tìm kiếm: ô nhập chiếm phần giữa, các điều khiển (lọc, nút) căn phải
	 */
	public static JPanel createSearchCard(JTextField txtSearch, JComponent... controls) {
		txtSearch.setPreferredSize(new Dimension(0, 36));

		JPanel pnlControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		pnlControls.setOpaque(false);
		for (JComponent c : controls) {
			pnlControls.add(c);
		}

		JPanel pnlCard = createWhiteCardPanel(new BorderLayout(10, 0));
		pnlCard.setBorder(new EmptyBorder(12, 14, 12, 14));
		pnlCard.add(txtSearch, BorderLayout.CENTER);
		pnlCard.add(pnlControls, BorderLayout.EAST);
		return pnlCard;
	}

	/**
	 * Tạo thẻ chứa bảng (có thanh cuộn); north và south có thể null
	 */
	public static JPanel createTableCard(JTable table, JComponent north, JComponent south) {
		JPanel pnlCard = createWhiteCardPanel(new BorderLayout(0, 10));
		pnlCard.setBorder(new EmptyBorder(12, 14, 12, 14));
		if (north != null) {
			pnlCard.add(north, BorderLayout.NORTH);
		}
		pnlCard.add(new JScrollPane(table), BorderLayout.CENTER);
		if (south != null) {
			pnlCard.add(south, BorderLayout.SOUTH);
		}
		return pnlCard;
	}

	/**
	 * Tạo nhãn trường nhập liệu trong form
	 */
	public static JLabel createFormLabel(String text) {
		JLabel lbl = new JLabel(text);
		lbl.setFont(FONT_REGULAR);
		lbl.setForeground(TEXT_PRIMARY);
		return lbl;
	}

	/**
	 * Tạo ô nhập liệu có placeholder và nút xóa nhanh
	 */
	public static JTextField createStyledTextField(String value, String placeholder) {
		JTextField txt = new JTextField(safeText(value, ""), 24);
		txt.setFont(FONT_REGULAR);
		txt.setPreferredSize(new Dimension(280, 36));
		txt.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
		txt.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
		txt.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
		return txt;
	}

	/**
	 * Tạo TableModel chỉ đọc (không cho sửa trực tiếp trên ô bảng)
	 */
	public static DefaultTableModel createReadOnlyTableModel(String[] columns) {
		return new DefaultTableModel(columns, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
	}

	/**
	 * Tạo JTable chuẩn giao diện hiện đại của dự án
	 */
	public static JTable createStyledTable(DefaultTableModel model) {
		JTable table = new JTable(model);
		table.setFont(FONT_REGULAR);
		table.setRowHeight(34);
		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setShowHorizontalLines(true);
		table.setGridColor(new Color(241, 245, 249));
		table.getTableHeader().setFont(FONT_BOLD);
		table.getTableHeader().setReorderingAllowed(false);
		return table;
	}

	public static String safeText(String value, String fallback) {
		return (value == null || value.isBlank()) ? fallback : value;
	}

	/**
	 * Số điện thoại hợp lệ: chỉ gồm chữ số, dấu +, -, khoảng trắng; dài 8-15 ký tự
	 */
	public static boolean isValidPhone(String phone) {
		return phone.matches("^[0-9+\\-\\s]{8,15}$");
	}

	/**
	 * Định dạng số tiền VND dạng 80.000 đ
	 */
	public static String formatMoney(double amount) {
		return String.format("%,.0f đ", amount).replace(',', '.');
	}

	/**
	 * Định dạng ngày dd/MM/yyyy; null thì trả về "-"
	 */
	public static String formatDate(Date date) {
		return date != null ? new SimpleDateFormat("dd/MM/yyyy").format(date) : "-";
	}

	public static void showInfo(Component parent, String message) {
		JOptionPane.showMessageDialog(parent, message, "Thành công", JOptionPane.INFORMATION_MESSAGE);
	}

	/**
	 * Hỏi xác nhận Có/Không; trả về true nếu người dùng chọn Có
	 */
	public static boolean confirm(Component parent, String message, String title, int messageType) {
		return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
				messageType) == JOptionPane.YES_OPTION;
	}

	/**
	 * Hiển thị form nhập liệu trong hộp thoại OK/Hủy; trả về true nếu người dùng chọn OK
	 */
	public static boolean showForm(Component parent, String title, Object... fields) {
		return JOptionPane.showConfirmDialog(parent, fields, title, JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
	}

	public static void showWarning(Component parent, String message) {
		JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.WARNING_MESSAGE);
	}

	public static void showError(Component parent, String message) {
		JOptionPane.showMessageDialog(parent, message, "Lỗi", JOptionPane.ERROR_MESSAGE);
	}

	/**
	 * Renderer tô màu trạng thái nổi bật trong bảng dữ liệu
	 */
	public static class StatusBadgeRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;

		public StatusBadgeRenderer() {
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
				boolean hasFocus, int row, int column) {
			JLabel lbl = (JLabel) super.getTableCellRendererComponent(
					table, value, isSelected, hasFocus, row, column);
			lbl.setHorizontalAlignment(SwingConstants.CENTER);
			lbl.setFont(FONT_BADGE);

			if (!isSelected && value != null) {
				String text = value.toString();
				if (text.equals("Có sẵn") || text.equals("Đã trả") || text.equals("Đã thanh toán")) {
					lbl.setForeground(SUCCESS_COLOR);
				} else if (text.equals("Đang được mượn") || text.equals("Đang mượn")) {
					lbl.setForeground(WARNING_COLOR);
				} else if (text.equals("Chưa thanh toán") || text.equals("Quá hạn")) {
					lbl.setForeground(DANGER_COLOR);
				} else {
					lbl.setForeground(TEXT_PRIMARY);
				}
			}
			return lbl;
		}
	}
}
