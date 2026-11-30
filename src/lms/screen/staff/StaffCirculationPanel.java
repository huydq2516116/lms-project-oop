package lms.screen.staff;

import java.awt.Dimension;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import lms.object.Loan;
import lms.person.Staff;
import lms.screen.util.ServiceCall;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;

/**
 * Panel Quản lý Mượn & Trả sách: lọc phiếu mượn, lập phiếu mới, nhận trả, gia hạn và thu tiền phạt.
 * Dùng chung cho Clerk và Librarian vì nghiệp vụ nằm ở lớp cha {@link Staff}.
 * Lớp con có thể thêm khối thống kê bằng {@code setTopExtras} và cập nhật nó trong {@link #onLoansLoaded}.
 */
public class StaffCirculationPanel extends TablePanel<Loan> {
	private static final long serialVersionUID = 1L;

	private final transient Staff staff;
	private final boolean demoMode;
	private final transient StaffMockData mockData;
	private final transient StaffViewListener viewListener;

	private final JTextField txtSearchLoan =
			UITheme.createStyledTextField("", "Tìm theo mã phiếu, mã sách hoặc mã độc giả...");
	private final JComboBox<String> cboLoanFilter = UITheme.createCombo(
			new String[] { "Tất cả", "Đang mượn", "Đã trả", "Chưa thanh toán phạt" }, 180, 36);

	private final JButton btnIssueLoan = UITheme.createPrimaryButton("Lập phiếu mượn mới");
	private final JButton btnRenewLoan = UITheme.createSecondaryButton("Gia hạn sách");
	private final JButton btnReturnBook = UITheme.createSecondaryButton("Nhận trả sách");
	private final JButton btnPayFine = UITheme.createSecondaryButton("Xác nhận thanh toán phạt");

	public StaffCirculationPanel(Staff staff, boolean demoMode, StaffMockData mockData,
			StaffViewListener listener) {
		super(new String[] { "Mã phiếu", "Mã sách", "Mã ĐG", "Ngày mượn", "Hạn trả", "Ngày trả", "Trạng thái",
				"Tiền phạt", "Thanh toán phạt" }, listener);
		this.staff = staff;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		table.getColumnModel().getColumn(0).setMaxWidth(85);
		table.getColumnModel().getColumn(1).setMaxWidth(85);
		table.getColumnModel().getColumn(2).setMaxWidth(85);
		table.getColumnModel().getColumn(6).setPreferredWidth(110);
		table.getColumnModel().getColumn(6).setCellRenderer(new UITheme.StatusBadgeRenderer());
		table.getColumnModel().getColumn(7).setPreferredWidth(100);
		table.getColumnModel().getColumn(8).setPreferredWidth(130);
		table.getColumnModel().getColumn(8).setCellRenderer(new UITheme.StatusBadgeRenderer());

		txtSearchLoan.addActionListener(e -> refreshTable());
		cboLoanFilter.addActionListener(e -> refreshTable());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(95, 36));
		btnRefresh.addActionListener(e -> loadLoansAsync());

		btnPayFine.setPreferredSize(new Dimension(195, 36));
		btnPayFine.addActionListener(e -> payFineAction());
		btnRenewLoan.setPreferredSize(new Dimension(120, 36));
		btnRenewLoan.addActionListener(e -> renewLoanAction());
		btnReturnBook.setPreferredSize(new Dimension(135, 36));
		btnReturnBook.addActionListener(e -> returnBookAction());
		btnIssueLoan.setPreferredSize(new Dimension(175, 36));
		btnIssueLoan.addActionListener(e -> issueLoanAction());

		layoutAsSearchPage(UITheme.createSearchCard(txtSearchLoan, cboLoanFilter, btnRefresh), null,
				UITheme.createActionBar(btnPayFine, btnRenewLoan, btnReturnBook, btnIssueLoan));
	}

	// =========================================================================
	// TẢI DỮ LIỆU
	// =========================================================================

	public void loadLoansAsync() {
		loadItems("phiếu mượn",
				() -> demoMode ? mockData.getAllMockLoans() : staff.getAllLoans(),
				this::onLoansLoaded);
	}

	/** Điểm mở rộng: được gọi trên luồng giao diện sau mỗi lần tải xong danh sách phiếu mượn. */
	protected void onLoansLoaded(List<Loan> loans) {
		// Mặc định không làm gì
	}

	// =========================================================================
	// XỬ LÝ NGHIỆP VỤ
	// =========================================================================

	private void issueLoanAction() {
		JTextField txtBorrowerId = UITheme.createStyledTextField("", "Mã độc giả (số)");
		JTextField txtBookId = UITheme.createStyledTextField("", "Mã sách (số)");

		if (!UITheme.showForm(this, "Lập phiếu mượn mới",
				"Mã độc giả:", txtBorrowerId,
				"Mã sách:", txtBookId)) {
			return;
		}

		int borrowerId;
		int bookId;
		try {
			borrowerId = Integer.parseInt(txtBorrowerId.getText().trim());
			bookId = Integer.parseInt(txtBookId.getText().trim());
		} catch (NumberFormatException ex) {
			UITheme.showWarning(this, "Mã độc giả và mã sách phải là số nguyên hợp lệ!");
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnIssueLoan).busy("Đang lập phiếu mượn...")
				.success("Lập phiếu mượn thành công!")
				.successDialog("Đã lập phiếu mượn cho Độc giả #" + borrowerId + ", Sách #" + bookId + ".")
				.then(viewListener::onDataChanged)
				.failure("Lỗi lập phiếu mượn", "Không thể lập phiếu mượn")
				.run(() -> {
					if (demoMode) {
						mockData.addMockLoan(bookId, borrowerId);
					} else {
						staff.checkOut(borrowerId, bookId);
					}
				});
	}

	private void returnBookAction() {
		Loan loan = requireSelection("Vui lòng chọn một phiếu mượn trong bảng để nhận trả sách!");
		if (loan == null) {
			return;
		}
		if (loan.getDateReturned() != null) {
			UITheme.showWarning(this, "Phiếu mượn #" + loan.getLoanId() + " đã được trả rồi!");
			return;
		}
		if (!UITheme.confirm(this, "Xác nhận nhận trả sách cho phiếu mượn #" + loan.getLoanId() + "?",
				"Xác nhận trả sách", JOptionPane.QUESTION_MESSAGE)) {
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnReturnBook).busy("Đang xử lý trả sách...")
				.success("Nhận trả sách thành công!")
				.successDialog("Đã nhận trả sách cho phiếu mượn #" + loan.getLoanId() + ".")
				.then(viewListener::onDataChanged)
				.failure("Lỗi trả sách", "Không thể xử lý trả sách")
				.run(() -> {
					if (demoMode) {
						mockData.returnMockLoan(loan.getLoanId());
					} else {
						staff.checkIn(loan.getLoanId());
					}
				});
	}

	private void payFineAction() {
		Loan loan = requireSelection("Vui lòng chọn một phiếu mượn để xác nhận thanh toán phạt!");
		if (loan == null) {
			return;
		}
		if (loan.isFinePaid()) {
			UITheme.showWarning(this, "Phiếu mượn #" + loan.getLoanId() + " đã thanh toán phạt rồi!");
			return;
		}
		if (loan.calculateFine() <= 0) {
			UITheme.showWarning(this, "Phiếu mượn #" + loan.getLoanId() + " không có tiền phạt (chưa trễ hạn)!");
			return;
		}
		if (!loan.isReturned()) {
			UITheme.showWarning(this, "Phiếu mượn #" + loan.getLoanId()
					+ " chưa được trả. Hãy nhận trả sách trước khi thu tiền phạt!");
			return;
		}
		if (!UITheme.confirm(this,
				"Xác nhận thu tiền phạt " + UITheme.formatMoney(loan.calculateFine())
						+ " (trễ " + loan.getOverdueDays() + " ngày) cho phiếu #" + loan.getLoanId() + "?",
				"Xác nhận thanh toán phạt", JOptionPane.QUESTION_MESSAGE)) {
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnPayFine).busy("Đang ghi nhận thanh toán phạt...")
				.success("Ghi nhận thanh toán phạt thành công!")
				.then(viewListener::onDataChanged)
				.failure("Lỗi thanh toán phạt", "Không thể ghi nhận thanh toán phạt")
				.run(() -> {
					if (demoMode) {
						mockData.payFineMockLoan(loan.getLoanId());
					} else {
						staff.recordFinePayment(loan.getLoanId());
					}
				});
	}

	private void renewLoanAction() {
		Loan loan = requireSelection("Vui lòng chọn một phiếu mượn trong bảng để gia hạn!");
		if (loan == null) {
			return;
		}
		if (loan.isReturned()) {
			UITheme.showWarning(this, "Phiếu mượn #" + loan.getLoanId() + " đã được trả, không thể gia hạn!");
			return;
		}
		if (loan.isOverdue()) {
			UITheme.showWarning(this, "Phiếu mượn #" + loan.getLoanId()
					+ " đã quá hạn. Hãy nhận trả sách và thu tiền phạt thay vì gia hạn!");
			return;
		}

		JTextField txtDays = UITheme.createStyledTextField("7", "Số ngày gia hạn (1-30)");
		if (!UITheme.showForm(this, "Gia hạn sách",
				"Phiếu mượn #" + loan.getLoanId() + " - hạn trả hiện tại: " + UITheme.formatDate(loan.getDueDate()),
				"Gia hạn thêm (ngày):", txtDays)) {
			return;
		}

		int days;
		try {
			days = Integer.parseInt(txtDays.getText().trim());
		} catch (NumberFormatException ex) {
			UITheme.showWarning(this, "Số ngày gia hạn phải là số nguyên hợp lệ!");
			return;
		}
		if (days < 1 || days > 30) {
			UITheme.showWarning(this, "Số ngày gia hạn phải từ 1 đến 30!");
			return;
		}

		int extraDays = days;
		ServiceCall.on(this, listener)
				.disabling(btnRenewLoan).busy("Đang gia hạn phiếu mượn...")
				.success("Gia hạn phiếu mượn thành công!")
				.successDialog("Đã gia hạn phiếu mượn #" + loan.getLoanId() + " thêm " + extraDays + " ngày.")
				.then(viewListener::onDataChanged)
				.failure("Lỗi gia hạn", "Không thể gia hạn phiếu mượn")
				.run(() -> {
					if (demoMode) {
						mockData.renewMockLoan(loan.getLoanId(), extraDays);
					} else {
						staff.renewLoan(loan, extraDays);
					}
				});
	}

	// =========================================================================
	// HIỂN THỊ BẢNG (Template Method của TablePanel)
	// =========================================================================

	@Override
	protected boolean accepts(Loan l) {
		boolean returned = l.getDateReturned() != null;
		boolean passesFilter = switch (cboLoanFilter.getSelectedIndex()) {
			case 1 -> !returned;
			case 2 -> returned;
			case 3 -> l.isFineDue();
			default -> true;
		};
		if (!passesFilter) {
			return false;
		}
		String keyword = txtSearchLoan.getText().trim().toLowerCase();
		return keyword.isEmpty()
				|| String.valueOf(l.getLoanId()).contains(keyword)
				|| String.valueOf(l.getBookId()).contains(keyword)
				|| String.valueOf(l.getBorrowerId()).contains(keyword);
	}

	@Override
	protected Object[] toRow(Loan l) {
		boolean returned = l.isReturned();
		double fine = l.calculateFine();
		return new Object[] {
				l.getLoanId(),
				l.getBookId(),
				l.getBorrowerId(),
				UITheme.formatDate(l.getIssuedDate()),
				UITheme.formatDate(l.getDueDate()),
				returned ? UITheme.formatDate(l.getDateReturned()) : "Chưa trả",
				// Trạng thái: đã trả / quá hạn (chưa trả mà trễ hạn) / đang mượn
				returned ? "Đã trả" : (l.isOverdue() ? "Quá hạn" : "Đang mượn"),
				fine > 0 ? UITheme.formatMoney(fine) : "-",
				fine <= 0 ? "Không phạt" : (l.isFinePaid() ? "Đã thanh toán" : "Chưa thanh toán")
		};
	}
}
