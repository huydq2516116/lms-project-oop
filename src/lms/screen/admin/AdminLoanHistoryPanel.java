package lms.screen.admin;

import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import lms.database.DatabaseOperations;
import lms.object.Loan;
import lms.screen.util.LoanView;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;
import lms.screen.util.ViewListener;

/**
 * Panel xem lịch sử mượn/trả sách toàn hệ thống (View Issued Books History) cho Administrator.
 */
public final class AdminLoanHistoryPanel extends TablePanel<Loan> {
	private static final long serialVersionUID = 1L;

	private final boolean demoMode;
	private final transient AdminMockData mockData;

	private final JTextField txtSearchLoan = UITheme.createStyledTextField("",
			"Tìm theo mã phiếu, mã sách, mã độc giả hoặc mã NV...");
	private final JComboBox<String> cboLoanFilter = UITheme.createCombo(new String[] {
			"Tất cả", "Đang mượn", "Đã trả", "Quá hạn chưa trả", "Chưa thanh toán phạt" }, 180, 36);

	public AdminLoanHistoryPanel(boolean demoMode, AdminMockData mockData, ViewListener listener) {
		super(new String[] { "Mã phiếu", "Mã sách", "Mã ĐG", "NV cấp", "Ngày mượn", "Hạn trả", "Ngày trả",
				"Trạng thái", "Tiền phạt", "Thanh toán phạt" }, listener);
		this.demoMode = demoMode;
		this.mockData = mockData;

		for (int col = 0; col <= 3; col++) {
			table.getColumnModel().getColumn(col).setMaxWidth(75);
		}
		table.getColumnModel().getColumn(7).setPreferredWidth(115);
		table.getColumnModel().getColumn(7).setCellRenderer(new UITheme.StatusBadgeRenderer());
		table.getColumnModel().getColumn(8).setPreferredWidth(100);
		table.getColumnModel().getColumn(9).setPreferredWidth(130);
		table.getColumnModel().getColumn(9).setCellRenderer(new UITheme.StatusBadgeRenderer());

		txtSearchLoan.addActionListener(e -> refreshTable());
		cboLoanFilter.addActionListener(e -> refreshTable());

		JButton btnSearch = UITheme.createPrimaryButton("Lọc");
		btnSearch.setPreferredSize(new Dimension(80, 36));
		btnSearch.addActionListener(e -> refreshTable());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(95, 36));
		btnRefresh.addActionListener(e -> {
			txtSearchLoan.setText("");
			cboLoanFilter.setSelectedIndex(0);
			loadLoansAsync();
		});

		JButton btnViewDetail = UITheme.createSecondaryButton("Xem chi tiết phiếu");
		btnViewDetail.setPreferredSize(new Dimension(155, 36));
		btnViewDetail.addActionListener(e -> showLoanDetailAction());

		layoutAsSearchPage(UITheme.createSearchCard(txtSearchLoan, cboLoanFilter, btnSearch, btnRefresh), null,
				UITheme.createActionBar(btnViewDetail));
	}

	public void loadLoansAsync() {
		loadItems("lịch sử mượn/trả",
				() -> demoMode ? mockData.getAllMockLoans() : DatabaseOperations.getAllLoans(), null);
	}

	private void showLoanDetailAction() {
		Loan l = requireSelection("Vui lòng chọn một phiếu mượn để xem chi tiết!");
		if (l == null) {
			return;
		}
		String receiver = l.getReceiverId() > 0 ? "#" + l.getReceiverId() : "Chưa có";
		String detail = String.format(
				"Mã phiếu: #%d%nMã sách: #%d%nMã độc giả: #%d%nNhân viên cấp: #%d%nNhân viên nhận trả: %s%n"
						+ "Ngày mượn: %s%nHạn trả: %s%nNgày trả: %s%nTrạng thái phạt: %s",
				l.getLoanId(), l.getBookId(), l.getBorrowerId(), l.getIssuerId(), receiver,
				UITheme.formatDate(l.getIssuedDate()), UITheme.formatDate(l.getDueDate()),
				LoanView.returnedDate(l),
				LoanView.fineStatus(l) + (l.calculateFine() > 0
						? " (" + LoanView.fineAmount(l) + ", trễ " + l.getOverdueDays() + " ngày)"
						: ""));
		JOptionPane.showMessageDialog(this, detail, "Chi tiết phiếu mượn", JOptionPane.INFORMATION_MESSAGE);
	}

	@Override
	protected boolean accepts(Loan l) {
		boolean passesFilter = switch (cboLoanFilter.getSelectedIndex()) {
			case 1 -> !l.isReturned();
			case 2 -> l.isReturned();
			case 3 -> !l.isReturned() && l.isOverdue();
			case 4 -> l.isFineDue();
			default -> true;
		};
		if (!passesFilter) {
			return false;
		}
		String keyword = txtSearchLoan.getText().trim().toLowerCase();
		return keyword.isEmpty()
				|| String.valueOf(l.getLoanId()).contains(keyword)
				|| String.valueOf(l.getBookId()).contains(keyword)
				|| String.valueOf(l.getBorrowerId()).contains(keyword)
				|| String.valueOf(l.getIssuerId()).contains(keyword);
	}

	@Override
	protected Object[] toRow(Loan l) {
		return new Object[] {
				l.getLoanId(),
				l.getBookId(),
				l.getBorrowerId(),
				l.getIssuerId(),
				UITheme.formatDate(l.getIssuedDate()),
				UITheme.formatDate(l.getDueDate()),
				LoanView.returnedDate(l),
				LoanView.status(l),
				LoanView.fineAmount(l),
				LoanView.fineStatus(l)
		};
	}
}
