package lms.screen.borrower;

import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import lms.object.Loan;
import lms.person.Borrower;
import lms.screen.util.LoanView;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;

/**
 * Panel hiển thị lịch sử phiếu mượn kèm bộ lọc trạng thái (Tất cả / Đang mượn / Đã trả).
 */
public final class LoansPanel extends TablePanel<Loan> {
	private static final long serialVersionUID = 1L;

	private final transient Borrower borrower;
	private final boolean demoMode;
	private final transient BorrowerMockData mockData;
	private final transient BorrowerViewListener viewListener;

	private final JComboBox<String> cboLoanFilter;

	public LoansPanel(Borrower borrower, boolean demoMode, BorrowerMockData mockData,
			BorrowerViewListener listener) {
		super(new String[] { "Mã phiếu", "Mã sách", "Ngày mượn", "Hạn trả", "Ngày trả", "Trạng thái", "Tiền phạt",
				"Thanh toán phạt" }, listener);
		this.borrower = borrower;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		table.getColumnModel().getColumn(0).setMaxWidth(95);
		table.getColumnModel().getColumn(1).setMaxWidth(95);
		table.getColumnModel().getColumn(5).setCellRenderer(new UITheme.StatusBadgeRenderer());
		table.getColumnModel().getColumn(7).setPreferredWidth(130);
		table.getColumnModel().getColumn(7).setCellRenderer(new UITheme.StatusBadgeRenderer());

		cboLoanFilter = UITheme.createCombo(new String[] { "Tất cả", "Đang mượn", "Đã trả" }, 130, 34);
		cboLoanFilter.addActionListener(e -> refreshTable());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(100, 34));
		btnRefresh.addActionListener(e -> loadLoansAsync());

		JPanel pnlRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		pnlRight.setOpaque(false);
		pnlRight.add(new JLabel("Lọc:"));
		pnlRight.add(cboLoanFilter);
		pnlRight.add(btnRefresh);

		layoutAsCard("Danh sách các phiếu mượn gắn với tài khoản của bạn", pnlRight, null);
	}

	public void loadLoansAsync() {
		loadItemsQuietly("lịch sử mượn",
				() -> demoMode ? mockData.createMockLoans() : borrower.getLoans(),
				loans -> viewListener.onLoansCountChanged(loans.size()));
	}

	@Override
	protected boolean accepts(Loan l) {
		return switch (cboLoanFilter.getSelectedIndex()) {
			case 1 -> l.getDateReturned() == null;
			case 2 -> l.getDateReturned() != null;
			default -> true;
		};
	}

	@Override
	protected Object[] toRow(Loan l) {
		return new Object[] {
				l.getLoanId(),
				l.getBookId(),
				UITheme.formatDate(l.getIssuedDate()),
				UITheme.formatDate(l.getDueDate()),
				LoanView.returnedDate(l),
				LoanView.status(l),
				LoanView.fineAmount(l),
				LoanView.fineStatus(l)
		};
	}
}
