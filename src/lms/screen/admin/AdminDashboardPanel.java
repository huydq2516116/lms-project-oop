package lms.screen.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import lms.database.DatabaseOperations;
import lms.object.Book;
import lms.object.HoldRequest;
import lms.object.Loan;
import lms.screen.util.Async;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;
import lms.screen.util.ViewListener;

/**
 * Panel Tổng quan hệ thống (Tab mặc định của AdministratorScreen).
 * Hiển thị các thẻ thống kê nhanh toàn thư viện và bảng hoạt động mượn/trả gần đây.
 */
public final class AdminDashboardPanel extends TablePanel<Loan> {
	private static final long serialVersionUID = 1L;
	private static final int MAX_RECENT_LOANS = 20;

	/** Số liệu tổng hợp được tính ở luồng nền rồi hiển thị một lần trên giao diện. */
	private record Snapshot(int totalBooks, int availableBooks, int issuedBooks, int borrowers, int holds,
			int activeLoans, int totalLoans, int unpaidFines, int overdueLoans, List<Loan> recentLoans) {
	}

	private final boolean demoMode;
	private final transient AdminMockData mockData;

	// 4 thẻ thống kê nhanh: con số chính + dòng chú thích
	private final JLabel lblStatTotalBooks = new JLabel("0");
	private final JLabel lblStatBooksDetail = new JLabel("Có sẵn: 0 | Đang mượn: 0");
	private final JLabel lblStatTotalBorrowers = new JLabel("0");
	private final JLabel lblStatHoldsDetail = new JLabel("Đặt giữ đang chờ: 0");
	private final JLabel lblStatActiveLoans = new JLabel("0");
	private final JLabel lblStatLoansDetail = new JLabel("Tổng phiếu mượn: 0");
	private final JLabel lblStatUnpaidFines = new JLabel("0");
	private final JLabel lblStatOverdueDetail = new JLabel("Quá hạn chưa trả: 0");

	public AdminDashboardPanel(boolean demoMode, AdminMockData mockData, ViewListener listener) {
		super(new String[] { "Mã phiếu", "Mã sách", "Mã ĐG", "Ngày mượn", "Hạn trả", "Ngày trả", "Trạng thái",
				"Tiền phạt" }, listener);
		this.demoMode = demoMode;
		this.mockData = mockData;

		setLayout(new BorderLayout(0, 14));
		setOpaque(false);

		// --- Khu vực 4 thẻ thống kê tổng quan ---
		JPanel pnlStats = new JPanel(new GridLayout(1, 4, 14, 0));
		pnlStats.setOpaque(false);
		pnlStats.add(UITheme.createStatCard("Tổng số đầu sách", lblStatTotalBooks, lblStatBooksDetail,
				UITheme.PRIMARY_COLOR));
		pnlStats.add(UITheme.createStatCard("Tổng số độc giả", lblStatTotalBorrowers, lblStatHoldsDetail,
				UITheme.SUCCESS_COLOR));
		pnlStats.add(UITheme.createStatCard("Sách đang mượn", lblStatActiveLoans, lblStatLoansDetail,
				UITheme.WARNING_COLOR));
		pnlStats.add(UITheme.createStatCard("Chưa thanh toán phạt", lblStatUnpaidFines, lblStatOverdueDetail,
				UITheme.DANGER_COLOR));
		add(pnlStats, BorderLayout.NORTH);

		// --- Bảng hoạt động mượn/trả gần đây ---
		for (int col = 0; col <= 2; col++) {
			table.getColumnModel().getColumn(col).setMaxWidth(85);
		}
		table.getColumnModel().getColumn(6).setPreferredWidth(115);
		table.getColumnModel().getColumn(6).setCellRenderer(new UITheme.StatusBadgeRenderer());
		table.getColumnModel().getColumn(7).setPreferredWidth(130);
		table.getColumnModel().getColumn(7).setCellRenderer(new UITheme.StatusBadgeRenderer());

		JLabel lblSectionTitle = new JLabel("Hoạt động mượn & trả gần đây");
		lblSectionTitle.setFont(UITheme.FONT_NAV_ACTIVE);
		lblSectionTitle.setForeground(UITheme.TEXT_PRIMARY);

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới thống kê");
		btnRefresh.setPreferredSize(new Dimension(145, 34));
		btnRefresh.addActionListener(e -> loadDashboardAsync());

		JPanel pnlCardHeader = new JPanel(new BorderLayout());
		pnlCardHeader.setOpaque(false);
		pnlCardHeader.add(lblSectionTitle, BorderLayout.WEST);
		pnlCardHeader.add(UITheme.createActionBar(0, btnRefresh), BorderLayout.EAST);

		JPanel pnlRecentCard = UITheme.createTableCard(table, pnlCardHeader, null);
		pnlRecentCard.setBorder(new EmptyBorder(14, 16, 14, 16));
		add(pnlRecentCard, BorderLayout.CENTER);
	}

	// =========================================================================
	// TẢI DỮ LIỆU TỔNG QUAN BẤT ĐỒNG BỘ
	// =========================================================================

	public void loadDashboardAsync() {
		listener.onStatusUpdate("Đang tải số liệu tổng quan hệ thống...", UITheme.PRIMARY_COLOR);
		Async.call(this::fetchSnapshot, snapshot -> {
			lblStatTotalBooks.setText(String.valueOf(snapshot.totalBooks()));
			lblStatBooksDetail.setText(
					"Có sẵn: " + snapshot.availableBooks() + " | Đang mượn: " + snapshot.issuedBooks());
			lblStatTotalBorrowers.setText(String.valueOf(snapshot.borrowers()));
			lblStatHoldsDetail.setText("Đặt giữ đang chờ: " + snapshot.holds());
			lblStatActiveLoans.setText(String.valueOf(snapshot.activeLoans()));
			lblStatLoansDetail.setText("Tổng phiếu mượn: " + snapshot.totalLoans());
			lblStatUnpaidFines.setText(String.valueOf(snapshot.unpaidFines()));
			lblStatOverdueDetail.setText("Quá hạn chưa trả: " + snapshot.overdueLoans());

			setItems(snapshot.recentLoans());
			listener.onStatusUpdate("Đã đồng bộ số liệu tổng quan hệ thống.", UITheme.TEXT_MUTED);
		}, ex -> {
			listener.onStatusUpdate("Lỗi tải tổng quan: " + ex.getMessage(), UITheme.DANGER_COLOR);
			UITheme.showError(this, "Không thể tải số liệu tổng quan:\n" + ex.getMessage());
		});
	}

	/** Lấy dữ liệu thô (DB hoặc mock) rồi tổng hợp thành {@link Snapshot}; chạy ở luồng nền. */
	private Snapshot fetchSnapshot() throws java.sql.SQLException {
		List<Book> books = demoMode ? mockData.getAllMockBooks() : DatabaseOperations.getAllBooks();
		List<Loan> loans = demoMode ? mockData.getAllMockLoans() : DatabaseOperations.getAllLoans();
		List<Object[]> borrowers = demoMode ? mockData.getAllMockBorrowers() : DatabaseOperations.searchBorrowers("");
		List<HoldRequest> holds = demoMode ? mockData.getAllMockHoldRequests() : DatabaseOperations.getAllHoldRequests();
		return summarize(orEmpty(books), orEmpty(loans), orEmpty(borrowers), orEmpty(holds));
	}

	private static Snapshot summarize(List<Book> books, List<Loan> loans, List<Object[]> borrowers,
			List<HoldRequest> holds) {
		int issuedBooks = (int) books.stream().filter(Book::isIssued).count();

		int activeLoans = 0;
		int overdueLoans = 0;
		Date now = new Date();
		for (Loan l : loans) {
			if (l.getDateReturned() == null) {
				activeLoans++;
				if (l.getDueDate() != null && l.getDueDate().before(now)) {
					overdueLoans++;
				}
			}
		}
		int unpaidFines = (int) loans.stream().filter(l -> !l.isFinePaid()).count();

		List<Loan> recent = new ArrayList<>(loans);
		recent.sort(Comparator.comparingInt(Loan::getLoanId).reversed());
		if (recent.size() > MAX_RECENT_LOANS) {
			recent = new ArrayList<>(recent.subList(0, MAX_RECENT_LOANS));
		}

		return new Snapshot(books.size(), books.size() - issuedBooks, issuedBooks, borrowers.size(), holds.size(),
				activeLoans, loans.size(), unpaidFines, overdueLoans, recent);
	}

	private static <E> List<E> orEmpty(List<E> list) {
		return list != null ? list : new ArrayList<>();
	}

	@Override
	protected Object[] toRow(Loan l) {
		boolean returned = l.getDateReturned() != null;
		return new Object[] {
				l.getLoanId(),
				l.getBookId(),
				l.getBorrowerId(),
				UITheme.formatDate(l.getIssuedDate()),
				UITheme.formatDate(l.getDueDate()),
				returned ? UITheme.formatDate(l.getDateReturned()) : "Chưa trả",
				returned ? "Đã trả" : "Đang mượn",
				l.isFinePaid() ? "Đã thanh toán" : "Chưa thanh toán"
		};
	}
}
