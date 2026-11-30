package lms.screen.borrower;

import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JOptionPane;

import lms.object.Book;
import lms.person.Borrower;
import lms.screen.common.BookCatalogPanel;
import lms.screen.util.ServiceCall;
import lms.screen.util.StatRow;
import lms.screen.util.StatRow.Stat;
import lms.screen.util.UITheme;

/**
 * Panel Tra cứu sách & Tổng quan của độc giả: kế thừa tra cứu sách chung, thêm 3 thẻ thống kê
 * cá nhân và nút đặt giữ sách.
 */
public final class CatalogPanel extends BookCatalogPanel {
	private static final long serialVersionUID = 1L;

	private final transient Borrower borrower;
	private final boolean demoMode;
	private final transient BorrowerMockData mockData;
	private final transient BorrowerViewListener viewListener;

	private final StatRow personalStats = new StatRow(
			new Stat("Sách đang mượn", UITheme.PRIMARY_COLOR),
			new Stat("Tổng lượt mượn", UITheme.SUCCESS_COLOR),
			new Stat("Đang đặt giữ", UITheme.WARNING_COLOR));
	private final JButton btnPlaceHold = UITheme.createPrimaryButton("Đặt giữ sách (Place Hold)");

	public CatalogPanel(Borrower borrower, boolean demoMode, BorrowerMockData mockData,
			BorrowerViewListener listener) {
		super(demoMode ? mockData::filterMockBooks : searchOf(borrower), listener, false);
		this.borrower = borrower;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		setTopExtras(personalStats);

		btnPlaceHold.setPreferredSize(new Dimension(190, 36));
		btnPlaceHold.addActionListener(e -> placeHoldAction());
		addAction(btnPlaceHold);
	}

	// =========================================================================
	// CẬP NHẬT THỐNG KÊ
	// =========================================================================

	public void updateBorrowedCount(int count) {
		personalStats.setValue(0, count);
	}

	public void updateLoansCount(int count) {
		personalStats.setValue(1, count);
	}

	public void updateHoldsCount(int count) {
		personalStats.setValue(2, count);
	}

	// =========================================================================
	// ĐẶT GIỮ SÁCH
	// =========================================================================

	private void placeHoldAction() {
		Book book = requireSelectedBook("Vui lòng chọn một cuốn sách trong bảng trước khi đặt giữ!");
		if (book == null) {
			return;
		}
		// Chỉ đặt giữ khi sách đang được người khác mượn (README); sách có sẵn thì mượn trực tiếp tại quầy
		if (!book.isIssued()) {
			UITheme.showWarning(this, "Sách \"" + book.getTitle()
					+ "\" đang có sẵn. Bạn có thể mượn trực tiếp tại quầy, không cần đặt giữ!");
			return;
		}
		if (!UITheme.confirm(this,
				"Bạn có muốn gửi yêu cầu đặt giữ cuốn sách:\n\"" + book.getTitle() + "\" (ID: " + book.getBookId() + ")?",
				"Xác nhận đặt giữ sách", JOptionPane.QUESTION_MESSAGE)) {
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnPlaceHold).busy("Đang gửi yêu cầu đặt giữ...")
				.success("Đã gửi yêu cầu đặt giữ sách thành công!")
				.successDialog("Đặt giữ thành công cuốn \"" + book.getTitle() + "\"!")
				.then(viewListener::onHoldPlaced)
				.failure("Lỗi đặt giữ sách", "Không thể đặt giữ sách")
				.run(() -> {
					if (demoMode) {
						mockData.addMockHoldRequest(book.getBookId());
					} else {
						borrower.placeHold(book);
					}
				});
	}
}
