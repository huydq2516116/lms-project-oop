package lms.screen.admin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatClientProperties;

import lms.database.DatabaseOperations;
import lms.object.Book;
import lms.screen.util.UITheme;

/**
 * Panel giám sát Kho sách thư viện dành cho Administrator (chỉ xem và tìm kiếm).
 */
public final class AdminBooksPanel extends JPanel {
	private static final long serialVersionUID = 1L;

	private final boolean demoMode;
	private final transient AdminMockData mockData;
	private final transient AdminViewListener listener;

	private transient List<Book> currentBooks = new ArrayList<>();
	private transient List<Book> displayedBooks = new ArrayList<>();

	// Thống kê kho sách
	private JLabel lblStatTotalBooks;
	private JLabel lblStatAvailableBooks;
	private JLabel lblStatIssuedBooks;

	// Tìm kiếm & bộ lọc
	private JTextField txtSearchBook;
	private JComboBox<String> cboSearchType;
	private JComboBox<String> cboStatusFilter;
	private JTable tblBooks;
	private DefaultTableModel modelBooks;

	public AdminBooksPanel(boolean demoMode, AdminMockData mockData, AdminViewListener listener) {
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.listener = listener;

		setLayout(new BorderLayout(0, 14));
		setOpaque(false);
		initUI();
	}

	private void initUI() {
		// --- 3 thẻ thống kê kho sách ---
		JPanel pnlStats = new JPanel(new GridLayout(1, 3, 14, 0));
		pnlStats.setOpaque(false);

		lblStatTotalBooks = new JLabel("0");
		lblStatAvailableBooks = new JLabel("0");
		lblStatIssuedBooks = new JLabel("0");

		pnlStats.add(createStatCard("Tổng số đầu sách", lblStatTotalBooks, UITheme.PRIMARY_COLOR));
		pnlStats.add(createStatCard("Sách có sẵn", lblStatAvailableBooks, UITheme.SUCCESS_COLOR));
		pnlStats.add(createStatCard("Sách đang được mượn", lblStatIssuedBooks, UITheme.WARNING_COLOR));

		// --- Thanh tìm kiếm & bộ lọc ---
		JPanel pnlSearchCard = UITheme.createWhiteCardPanel(new BorderLayout(10, 0));
		pnlSearchCard.setBorder(new EmptyBorder(12, 14, 12, 14));

		txtSearchBook = UITheme.createStyledTextField("", "Nhập tên sách, tác giả hoặc chủ đề...");
		txtSearchBook.setPreferredSize(new Dimension(0, 36));
		txtSearchBook.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					searchBooksAction();
				}
			}
		});

		cboSearchType = new JComboBox<>(new String[] { "Tất cả", "Tên sách", "Tác giả", "Chủ đề" });
		cboSearchType.setFont(UITheme.FONT_REGULAR);
		cboSearchType.setPreferredSize(new Dimension(120, 36));
		cboSearchType.putClientProperty(FlatClientProperties.STYLE, "arc: 8");

		cboStatusFilter = new JComboBox<>(new String[] { "Tất cả", "Có sẵn", "Đang được mượn" });
		cboStatusFilter.setFont(UITheme.FONT_REGULAR);
		cboStatusFilter.setPreferredSize(new Dimension(145, 36));
		cboStatusFilter.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
		cboStatusFilter.addActionListener(e -> renderBooksTable());

		JButton btnSearch = UITheme.createPrimaryButton("Tìm kiếm");
		btnSearch.setPreferredSize(new Dimension(100, 36));
		btnSearch.addActionListener(e -> searchBooksAction());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(90, 36));
		btnRefresh.addActionListener(e -> refreshBooks());

		JPanel pnlSearchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		pnlSearchControls.setOpaque(false);
		pnlSearchControls.add(cboSearchType);
		pnlSearchControls.add(cboStatusFilter);
		pnlSearchControls.add(btnSearch);
		pnlSearchControls.add(btnRefresh);

		pnlSearchCard.add(txtSearchBook, BorderLayout.CENTER);
		pnlSearchCard.add(pnlSearchControls, BorderLayout.EAST);

		JPanel pnlTop = new JPanel(new BorderLayout(0, 12));
		pnlTop.setOpaque(false);
		pnlTop.add(pnlStats, BorderLayout.NORTH);
		pnlTop.add(pnlSearchCard, BorderLayout.SOUTH);

		add(pnlTop, BorderLayout.NORTH);

		// --- Bảng danh sách sách ---
		String[] columns = { "Mã sách", "Tên sách", "Tác giả", "Chủ đề", "Trạng thái" };
		modelBooks = UITheme.createReadOnlyTableModel(columns);
		tblBooks = UITheme.createStyledTable(modelBooks);
		tblBooks.getColumnModel().getColumn(0).setPreferredWidth(80);
		tblBooks.getColumnModel().getColumn(0).setMaxWidth(95);
		tblBooks.getColumnModel().getColumn(1).setPreferredWidth(260);
		tblBooks.getColumnModel().getColumn(4).setPreferredWidth(135);
		tblBooks.getColumnModel().getColumn(4).setCellRenderer(new UITheme.StatusBadgeRenderer());

		JPanel pnlTableCard = UITheme.createWhiteCardPanel(new BorderLayout(0, 10));
		pnlTableCard.setBorder(new EmptyBorder(12, 14, 12, 14));
		pnlTableCard.add(new JScrollPane(tblBooks), BorderLayout.CENTER);

		// --- Nút xem chi tiết ---
		JPanel pnlActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		pnlActions.setOpaque(false);

		JButton btnBookDetail = UITheme.createSecondaryButton("Xem chi tiết");
		btnBookDetail.setPreferredSize(new Dimension(125, 36));
		btnBookDetail.addActionListener(e -> showBookDetailAction());

		pnlActions.add(btnBookDetail);
		pnlTableCard.add(pnlActions, BorderLayout.SOUTH);

		add(pnlTableCard, BorderLayout.CENTER);
	}

	private JPanel createStatCard(String title, JLabel lblValue, Color accent) {
		JPanel pnlCard = UITheme.createWhiteCardPanel(new BorderLayout(0, 4));
		pnlCard.setBorder(new EmptyBorder(14, 16, 14, 16));

		JLabel lblTitle = new JLabel(title);
		lblTitle.setFont(UITheme.FONT_REGULAR);
		lblTitle.setForeground(UITheme.TEXT_MUTED);

		lblValue.setFont(UITheme.FONT_STAT);
		lblValue.setForeground(accent);

		pnlCard.add(lblTitle, BorderLayout.NORTH);
		pnlCard.add(lblValue, BorderLayout.CENTER);
		return pnlCard;
	}

	// =========================================================================
	// TẢI DỮ LIỆU & TÌM KIẾM
	// =========================================================================

	public void refreshBooks() {
		txtSearchBook.setText("");
		cboSearchType.setSelectedIndex(0);
		cboStatusFilter.setSelectedIndex(0);
		loadBooksAsync("ALL", "");
	}

	public void loadBooksAsync(String mode, String keyword) {
		listener.onStatusUpdate("Đang tải danh sách kho sách...", UITheme.PRIMARY_COLOR);
		new Thread(() -> {
			try {
				List<Book> result;
				List<Book> allForStats;
				if (demoMode) {
					result = mockData.filterMockBooks(mode, keyword);
					allForStats = mockData.getAllMockBooks();
				} else {
					result = switch (mode) {
						case "TITLE" -> DatabaseOperations.getBooksByTitle(keyword);
						case "AUTHOR" -> DatabaseOperations.getBooksByAuthor(keyword);
						case "SUBJECT" -> DatabaseOperations.getBooksBySubject(keyword);
						default -> DatabaseOperations.getAllBooks();
					};
					allForStats = "ALL".equals(mode) ? result : DatabaseOperations.getAllBooks();
				}

				final List<Book> loadedBooks = result != null ? result : new ArrayList<>();
				final List<Book> statsBooks = allForStats != null ? allForStats : loadedBooks;
				SwingUtilities.invokeLater(() -> {
					currentBooks = loadedBooks;
					renderBooksTable();
					updateStats(statsBooks);
					listener.onStatusUpdate("Đã tải " + displayedBooks.size() + " đầu sách.", UITheme.TEXT_MUTED);
				});
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> {
					listener.onStatusUpdate("Lỗi tải kho sách: " + ex.getMessage(), UITheme.DANGER_COLOR);
					UITheme.showError(this, "Không thể tải danh sách sách:\n" + ex.getMessage());
				});
			}
		}).start();
	}

	private void searchBooksAction() {
		String keyword = txtSearchBook.getText().trim();
		int typeIdx = cboSearchType.getSelectedIndex();

		if (typeIdx == 0 && keyword.isEmpty()) {
			loadBooksAsync("ALL", "");
			return;
		}
		if (keyword.isEmpty()) {
			UITheme.showWarning(this, "Vui lòng nhập từ khóa tìm kiếm!");
			txtSearchBook.requestFocusInWindow();
			return;
		}

		String mode = switch (typeIdx) {
			case 1 -> "TITLE";
			case 2 -> "AUTHOR";
			case 3 -> "SUBJECT";
			default -> "TITLE";
		};
		loadBooksAsync(mode, keyword);
	}

	private void showBookDetailAction() {
		int selectedRow = tblBooks.getSelectedRow();
		if (selectedRow < 0 || selectedRow >= displayedBooks.size()) {
			UITheme.showWarning(this, "Vui lòng chọn một cuốn sách trong bảng để xem chi tiết!");
			return;
		}

		Book b = displayedBooks.get(selectedRow);
		String detail = String.format(
				"Mã sách: #%d%nTên sách: %s%nTác giả: %s%nChủ đề: %s%nTrạng thái: %s",
				b.getBookId(), b.getTitle(), b.getAuthor(), b.getSubject(),
				b.isIssued() ? "Đang được mượn" : "Có sẵn");
		JOptionPane.showMessageDialog(this, detail, "Thông tin chi tiết sách", JOptionPane.INFORMATION_MESSAGE);
	}

	private void updateStats(List<Book> allBooks) {
		int total = allBooks.size();
		int issued = 0;
		for (Book b : allBooks) {
			if (b.isIssued()) {
				issued++;
			}
		}
		lblStatTotalBooks.setText(String.valueOf(total));
		lblStatAvailableBooks.setText(String.valueOf(total - issued));
		lblStatIssuedBooks.setText(String.valueOf(issued));
	}

	private void renderBooksTable() {
		modelBooks.setRowCount(0);
		displayedBooks = new ArrayList<>();
		int statusIdx = cboStatusFilter != null ? cboStatusFilter.getSelectedIndex() : 0;

		for (Book b : currentBooks) {
			if (statusIdx == 1 && b.isIssued()) {
				continue;
			}
			if (statusIdx == 2 && !b.isIssued()) {
				continue;
			}
			displayedBooks.add(b);
			modelBooks.addRow(new Object[] {
					b.getBookId(),
					b.getTitle(),
					b.getAuthor(),
					b.getSubject(),
					b.isIssued() ? "Đang được mượn" : "Có sẵn"
			});
		}
	}
}
