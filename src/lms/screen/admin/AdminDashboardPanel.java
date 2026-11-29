package lms.screen.admin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import lms.database.DatabaseOperations;
import lms.object.Book;
import lms.object.HoldRequest;
import lms.object.Loan;
import lms.screen.util.UITheme;

/**
 * Panel Tổng quan hệ thống (Tab mặc định của AdministratorScreen).
 * Hiển thị các thẻ thống kê nhanh toàn thư viện và bảng hoạt động mượn/trả gần đây.
 */
public final class AdminDashboardPanel extends JPanel {
	private static final long serialVersionUID = 1L;
	private static final int MAX_RECENT_LOANS = 20;

	private final boolean demoMode;
	private final transient AdminMockData mockData;
	private final transient AdminViewListener listener;

	// 4 thẻ thống kê nhanh
	private JLabel lblStatTotalBooks;
	private JLabel lblStatBooksDetail;
	private JLabel lblStatTotalBorrowers;
	private JLabel lblStatHoldsDetail;
	private JLabel lblStatActiveLoans;
	private JLabel lblStatLoansDetail;
	private JLabel lblStatUnpaidFines;
	private JLabel lblStatOverdueDetail;

	// Bảng hoạt động gần đây
	private JTable tblRecentLoans;
	private DefaultTableModel modelRecentLoans;

	public AdminDashboardPanel(boolean demoMode, AdminMockData mockData, AdminViewListener listener) {
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.listener = listener;

		setLayout(new BorderLayout(0, 14));
		setOpaque(false);
		initUI();
	}

	private void initUI() {
		// --- Khu vực 4 thẻ thống kê tổng quan ---
		JPanel pnlStats = new JPanel(new GridLayout(1, 4, 14, 0));
		pnlStats.setOpaque(false);

		lblStatTotalBooks = new JLabel("0");
		lblStatBooksDetail = new JLabel("Có sẵn: 0 | Đang mượn: 0");
		lblStatTotalBorrowers = new JLabel("0");
		lblStatHoldsDetail = new JLabel("Đặt giữ đang chờ: 0");
		lblStatActiveLoans = new JLabel("0");
		lblStatLoansDetail = new JLabel("Tổng phiếu mượn: 0");
		lblStatUnpaidFines = new JLabel("0");
		lblStatOverdueDetail = new JLabel("Quá hạn chưa trả: 0");

		pnlStats.add(createStatCard("Tổng số đầu sách", lblStatTotalBooks, lblStatBooksDetail, UITheme.PRIMARY_COLOR));
		pnlStats.add(createStatCard("Tổng số độc giả", lblStatTotalBorrowers, lblStatHoldsDetail, UITheme.SUCCESS_COLOR));
		pnlStats.add(createStatCard("Sách đang mượn", lblStatActiveLoans, lblStatLoansDetail, UITheme.WARNING_COLOR));
		pnlStats.add(createStatCard("Chưa thanh toán phạt", lblStatUnpaidFines, lblStatOverdueDetail, UITheme.DANGER_COLOR));

		add(pnlStats, BorderLayout.NORTH);

		// --- Bảng hoạt động mượn/trả gần đây ---
		JPanel pnlRecentCard = UITheme.createWhiteCardPanel(new BorderLayout(0, 10));
		pnlRecentCard.setBorder(new EmptyBorder(14, 16, 14, 16));

		JPanel pnlCardHeader = new JPanel(new BorderLayout());
		pnlCardHeader.setOpaque(false);

		JLabel lblSectionTitle = new JLabel("Hoạt động mượn & trả gần đây");
		lblSectionTitle.setFont(UITheme.FONT_NAV_ACTIVE);
		lblSectionTitle.setForeground(UITheme.TEXT_PRIMARY);

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới thống kê");
		btnRefresh.setPreferredSize(new Dimension(145, 34));
		btnRefresh.addActionListener(e -> loadDashboardAsync());

		JPanel pnlHeaderRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		pnlHeaderRight.setOpaque(false);
		pnlHeaderRight.add(btnRefresh);

		pnlCardHeader.add(lblSectionTitle, BorderLayout.WEST);
		pnlCardHeader.add(pnlHeaderRight, BorderLayout.EAST);

		String[] columns = { "Mã phiếu", "Mã sách", "Mã ĐG", "Ngày mượn", "Hạn trả", "Ngày trả", "Trạng thái", "Tiền phạt" };
		modelRecentLoans = UITheme.createReadOnlyTableModel(columns);
		tblRecentLoans = UITheme.createStyledTable(modelRecentLoans);
		tblRecentLoans.getColumnModel().getColumn(0).setMaxWidth(85);
		tblRecentLoans.getColumnModel().getColumn(1).setMaxWidth(85);
		tblRecentLoans.getColumnModel().getColumn(2).setMaxWidth(85);
		tblRecentLoans.getColumnModel().getColumn(6).setPreferredWidth(115);
		tblRecentLoans.getColumnModel().getColumn(6).setCellRenderer(new UITheme.StatusBadgeRenderer());
		tblRecentLoans.getColumnModel().getColumn(7).setPreferredWidth(130);
		tblRecentLoans.getColumnModel().getColumn(7).setCellRenderer(new UITheme.StatusBadgeRenderer());

		pnlRecentCard.add(pnlCardHeader, BorderLayout.NORTH);
		pnlRecentCard.add(new JScrollPane(tblRecentLoans), BorderLayout.CENTER);

		add(pnlRecentCard, BorderLayout.CENTER);
	}

	private JPanel createStatCard(String title, JLabel lblValue, JLabel lblDetail, Color accent) {
		JPanel pnlCard = UITheme.createWhiteCardPanel(new BorderLayout(0, 4));
		pnlCard.setBorder(new EmptyBorder(14, 16, 14, 16));

		JLabel lblTitle = new JLabel(title);
		lblTitle.setFont(UITheme.FONT_REGULAR);
		lblTitle.setForeground(UITheme.TEXT_MUTED);

		lblValue.setFont(UITheme.FONT_STAT);
		lblValue.setForeground(accent);

		lblDetail.setFont(UITheme.FONT_SUB_SMALL);
		lblDetail.setForeground(UITheme.TEXT_MUTED);

		pnlCard.add(lblTitle, BorderLayout.NORTH);
		pnlCard.add(lblValue, BorderLayout.CENTER);
		pnlCard.add(lblDetail, BorderLayout.SOUTH);
		return pnlCard;
	}

	// =========================================================================
	// TẢI DỮ LIỆU TỔNG QUAN BẤT ĐỒNG BỘ
	// =========================================================================

	public void loadDashboardAsync() {
		listener.onStatusUpdate("Đang tải số liệu tổng quan hệ thống...", UITheme.PRIMARY_COLOR);
		new Thread(() -> {
			try {
				List<Book> books = demoMode ? mockData.getAllMockBooks() : DatabaseOperations.getAllBooks();
				List<Loan> loans = demoMode ? mockData.getAllMockLoans() : DatabaseOperations.getAllLoans();
				List<Object[]> borrowers = demoMode ? mockData.getAllMockBorrowers() : DatabaseOperations.searchBorrowers("");
				List<HoldRequest> holds = demoMode ? mockData.getAllMockHoldRequests() : DatabaseOperations.getAllHoldRequests();

				List<Book> safeBooks = books != null ? books : new ArrayList<>();
				List<Loan> safeLoans = loans != null ? loans : new ArrayList<>();
				List<Object[]> safeBorrowers = borrowers != null ? borrowers : new ArrayList<>();
				List<HoldRequest> safeHolds = holds != null ? holds : new ArrayList<>();

				int totalBooks = safeBooks.size();
				int issuedBooks = 0;
				for (Book b : safeBooks) {
					if (b.isIssued()) {
						issuedBooks++;
					}
				}
				int availableBooks = totalBooks - issuedBooks;

				int activeLoans = 0;
				int unpaidFines = 0;
				int overdueLoans = 0;
				Date now = new Date();
				for (Loan l : safeLoans) {
					boolean returned = l.getDateReturned() != null;
					if (!returned) {
						activeLoans++;
						if (l.getDueDate() != null && l.getDueDate().before(now)) {
							overdueLoans++;
						}
					}
					if (!l.isFinePaid()) {
						unpaidFines++;
					}
				}

				List<Loan> sortedLoans = new ArrayList<>(safeLoans);
				sortedLoans.sort(Comparator.comparingInt(Loan::getLoanId).reversed());
				if (sortedLoans.size() > MAX_RECENT_LOANS) {
					sortedLoans = new ArrayList<>(sortedLoans.subList(0, MAX_RECENT_LOANS));
				}

				final int fTotalBooks = totalBooks;
				final int fAvailableBooks = availableBooks;
				final int fIssuedBooks = issuedBooks;
				final int fTotalBorrowers = safeBorrowers.size();
				final int fTotalHolds = safeHolds.size();
				final int fActiveLoans = activeLoans;
				final int fTotalLoans = safeLoans.size();
				final int fUnpaidFines = unpaidFines;
				final int fOverdueLoans = overdueLoans;
				final List<Loan> fRecentLoans = sortedLoans;

				SwingUtilities.invokeLater(() -> {
					lblStatTotalBooks.setText(String.valueOf(fTotalBooks));
					lblStatBooksDetail.setText("Có sẵn: " + fAvailableBooks + " | Đang mượn: " + fIssuedBooks);
					lblStatTotalBorrowers.setText(String.valueOf(fTotalBorrowers));
					lblStatHoldsDetail.setText("Đặt giữ đang chờ: " + fTotalHolds);
					lblStatActiveLoans.setText(String.valueOf(fActiveLoans));
					lblStatLoansDetail.setText("Tổng phiếu mượn: " + fTotalLoans);
					lblStatUnpaidFines.setText(String.valueOf(fUnpaidFines));
					lblStatOverdueDetail.setText("Quá hạn chưa trả: " + fOverdueLoans);

					renderRecentLoans(fRecentLoans);
					listener.onStatusUpdate("Đã đồng bộ số liệu tổng quan hệ thống.", UITheme.TEXT_MUTED);
				});
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> {
					listener.onStatusUpdate("Lỗi tải tổng quan: " + ex.getMessage(), UITheme.DANGER_COLOR);
					UITheme.showError(this, "Không thể tải số liệu tổng quan:\n" + ex.getMessage());
				});
			}
		}).start();
	}

	private void renderRecentLoans(List<Loan> recentLoans) {
		modelRecentLoans.setRowCount(0);
		SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
		for (Loan l : recentLoans) {
			boolean returned = l.getDateReturned() != null;
			String issuedStr = l.getIssuedDate() != null ? sdf.format(l.getIssuedDate()) : "-";
			String dueStr = l.getDueDate() != null ? sdf.format(l.getDueDate()) : "-";
			String returnedStr = returned ? sdf.format(l.getDateReturned()) : "Chưa trả";
			String statusStr = returned ? "Đã trả" : "Đang mượn";
			String fineStr = l.isFinePaid() ? "Đã thanh toán" : "Chưa thanh toán";

			modelRecentLoans.addRow(new Object[] {
					l.getLoanId(),
					l.getBookId(),
					l.getBorrowerId(),
					issuedStr,
					dueStr,
					returnedStr,
					statusStr,
					fineStr
			});
		}
	}
}
