package lms.screen.borrower;

import java.awt.Dimension;

import javax.swing.JButton;

import lms.object.Book;
import lms.person.Borrower;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;

/**
 * Panel hiển thị danh sách các đầu sách độc giả đang mượn.
 */
public final class BorrowedPanel extends TablePanel<Book> {
	private static final long serialVersionUID = 1L;

	private final transient Borrower borrower;
	private final boolean demoMode;
	private final transient BorrowerMockData mockData;
	private final transient BorrowerViewListener viewListener;

	public BorrowedPanel(Borrower borrower, boolean demoMode, BorrowerMockData mockData,
			BorrowerViewListener listener) {
		super(new String[] { "Mã sách", "Tên sách", "Tác giả", "Chủ đề", "Trạng thái" }, listener);
		this.borrower = borrower;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		table.getColumnModel().getColumn(0).setMaxWidth(95);
		table.getColumnModel().getColumn(4).setCellRenderer(new UITheme.StatusBadgeRenderer());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(100, 34));
		btnRefresh.addActionListener(e -> loadBorrowedBooksAsync());

		layoutAsCard("Các đầu sách bạn đang giữ (chưa hoàn tất trả/thanh toán phạt)", btnRefresh, null);
	}

	public void loadBorrowedBooksAsync() {
		loadItemsQuietly("sách đang mượn",
				() -> demoMode ? mockData.createMockBorrowedBooks() : borrower.getBorrowedBooks(),
				books -> viewListener.onBorrowedCountChanged(books.size()));
	}

	@Override
	protected Object[] toRow(Book b) {
		return new Object[] { b.getBookId(), b.getTitle(), b.getAuthor(), b.getSubject(), "Đang mượn" };
	}
}
