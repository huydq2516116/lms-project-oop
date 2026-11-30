package lms.screen.librarian;

import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import lms.object.Book;
import lms.person.Librarian;
import lms.screen.common.BookCatalogPanel;
import lms.screen.staff.StaffViewListener;
import lms.screen.util.ServiceCall;
import lms.screen.util.UITheme;

/**
 * Panel Quản lý Kho sách của Thủ thư: kế thừa tra cứu / thống kê / lọc trạng thái của kho sách
 * và thay phần nút bằng thêm, sửa, xóa sách (CRUD).
 */
public final class ManageBooksPanel extends BookCatalogPanel {
	private static final long serialVersionUID = 1L;

	private final transient Librarian librarian;
	private final boolean demoMode;
	private final transient LibrarianMockData mockData;
	private final transient StaffViewListener viewListener;

	private final JButton btnAddBook = UITheme.createPrimaryButton("Thêm sách mới");
	private final JButton btnEditBook = UITheme.createSecondaryButton("Chỉnh sửa sách");
	private final JButton btnDeleteBook = UITheme.createDangerButton("Xóa sách");

	public ManageBooksPanel(Librarian librarian, boolean demoMode, LibrarianMockData mockData,
			StaffViewListener listener) {
		super(demoMode ? mockData::filterMockBooks : searchOf(librarian), listener, true);
		this.librarian = librarian;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		btnDeleteBook.setPreferredSize(new Dimension(115, 36));
		btnDeleteBook.addActionListener(e -> deleteBookAction());
		btnEditBook.setPreferredSize(new Dimension(140, 36));
		btnEditBook.addActionListener(e -> editBookAction());
		btnAddBook.setPreferredSize(new Dimension(145, 36));
		btnAddBook.addActionListener(e -> addBookAction());

		setActions(btnDeleteBook, btnEditBook, btnAddBook);
	}

	private void addBookAction() {
		JTextField txtTitle = UITheme.createStyledTextField("", "Nhập tên sách...");
		JTextField txtAuthor = UITheme.createStyledTextField("", "Nhập tên tác giả...");
		JTextField txtSubject = UITheme.createStyledTextField("", "Nhập chủ đề / thể loại...");

		if (!UITheme.showForm(this, "Thêm sách mới vào thư viện",
				"Tên sách:", txtTitle,
				"Tác giả:", txtAuthor,
				"Chủ đề:", txtSubject)) {
			return;
		}

		String title = txtTitle.getText().trim();
		String author = txtAuthor.getText().trim();
		String subject = txtSubject.getText().trim();
		if (title.isEmpty() || author.isEmpty() || subject.isEmpty()) {
			UITheme.showWarning(this, "Vui lòng nhập đầy đủ Tên sách, Tác giả và Chủ đề!");
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnAddBook).busy("Đang thêm sách mới...")
				.success("Thêm sách mới thành công!")
				.successDialog("Đã thêm đầu sách \"" + title + "\" thành công!")
				.then(viewListener::onDataChanged)
				.failure("Lỗi thêm sách", "Không thể thêm sách mới")
				.run(() -> {
					if (demoMode) {
						mockData.addMockBook(title, author, subject);
					} else {
						librarian.createBook(title, author, subject);
					}
				});
	}

	private void editBookAction() {
		Book selected = requireSelectedBook("Vui lòng chọn một cuốn sách trong bảng để chỉnh sửa!");
		if (selected == null) {
			return;
		}

		JLabel lblBookId = UITheme.createFormLabel("Mã sách: #" + selected.getBookId());
		lblBookId.setFont(UITheme.FONT_BOLD);
		lblBookId.setForeground(UITheme.PRIMARY_COLOR);

		JTextField txtTitle = UITheme.createStyledTextField(selected.getTitle(), "Nhập tên sách...");
		JTextField txtAuthor = UITheme.createStyledTextField(selected.getAuthor(), "Nhập tác giả...");
		JTextField txtSubject = UITheme.createStyledTextField(selected.getSubject(), "Nhập chủ đề...");
		// Trạng thái mượn chỉ đọc: do nghiệp vụ lập phiếu mượn / nhận trả sách cập nhật,
		// không cho sửa tay để tránh lệch với bảng phiếu mượn
		JLabel lblStatus = UITheme.createFormLabel(selected.isIssued() ? "Đang được mượn" : "Có sẵn");

		if (!UITheme.showForm(this, "Chỉnh sửa thông tin sách",
				lblBookId,
				"Tên sách:", txtTitle,
				"Tác giả:", txtAuthor,
				"Chủ đề:", txtSubject,
				"Trạng thái (chỉ đọc):", lblStatus)) {
			return;
		}

		String newTitle = txtTitle.getText().trim();
		String newAuthor = txtAuthor.getText().trim();
		String newSubject = txtSubject.getText().trim();
		boolean issued = selected.isIssued(); // giữ nguyên trạng thái mượn hiện tại
		if (newTitle.isEmpty() || newAuthor.isEmpty() || newSubject.isEmpty()) {
			UITheme.showWarning(this, "Tên sách, tác giả và chủ đề không được để trống!");
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnEditBook).busy("Đang cập nhật thông tin sách...")
				.success("Cập nhật thông tin sách thành công!")
				.successDialog("Đã cập nhật sách #" + selected.getBookId() + " thành công!")
				.then(viewListener::onDataChanged)
				.failure("Lỗi cập nhật sách", "Không thể cập nhật thông tin sách")
				.run(() -> {
					if (demoMode) {
						mockData.updateMockBook(selected.getBookId(), newTitle, newAuthor, newSubject, issued);
					} else {
						librarian.updateBook(selected.getBookId(), newTitle, newAuthor, newSubject, issued);
					}
				});
	}

	private void deleteBookAction() {
		Book selected = requireSelectedBook("Vui lòng chọn một cuốn sách cần xóa!");
		if (selected == null) {
			return;
		}
		if (selected.isIssued()) {
			UITheme.showWarning(this,
					"Không thể xóa cuốn sách \"" + selected.getTitle() + "\" vì sách đang được mượn!");
			return;
		}
		if (!UITheme.confirm(this,
				"Bạn chắc chắn muốn xóa cuốn sách:\n\"" + selected.getTitle() + "\" (Mã #" + selected.getBookId() + ")?",
				"Xác nhận xóa sách", JOptionPane.WARNING_MESSAGE)) {
			return;
		}

		ServiceCall.on(this, listener)
				.disabling(btnDeleteBook).busy("Đang xóa sách...")
				.success("Đã xóa sách #" + selected.getBookId() + ".")
				.then(viewListener::onDataChanged)
				.failure("Lỗi xóa sách", "Không thể xóa sách")
				.run(() -> {
					if (demoMode) {
						mockData.deleteMockBook(selected.getBookId());
					} else {
						librarian.deleteBook(selected.getBookId());
					}
				});
	}
}
