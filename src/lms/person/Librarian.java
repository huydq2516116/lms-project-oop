package lms.person;

import java.sql.SQLException;

import lms.database.DatabaseOperations;
import lms.object.Book;
import lms.object.Loan;

public class Librarian extends Staff {
	private final int officeNo;
	public Librarian(int id, int officeNo ,String userName, String password, String name, String address, String phoneNo, double salary) {
		super(id, userName, password, name, address, phoneNo, salary);
		this.officeNo = officeNo;
	}
	public int getOfficeNo() {
		return officeNo;
	}

	// Add a new book to the collection
    public void createBook(String title, String author, String subject) throws SQLException {

        requireBookInfo(title, author, subject);
        DatabaseOperations.createBook(title.trim(), author.trim(), subject.trim());
    }

    // Remove a book from the collection
    // Không xóa sách không tồn tại, đang được mượn (còn phiếu chưa trả) hoặc còn yêu cầu đặt giữ
    public void deleteBook(int bookId) throws SQLException {

        Book book = DatabaseOperations.getBookById(bookId);
        if (book == null) {
            throw new SQLException("Sách #" + bookId + " không tồn tại.");
        }
        if (book.isIssued()) {
            throw new SQLException("Không thể xóa sách \"" + book.getTitle() + "\" vì sách đang được mượn.");
        }
        for (Loan loan : DatabaseOperations.getLoansByBookId(bookId)) {
            if (!loan.isReturned()) {
                throw new SQLException("Không thể xóa sách \"" + book.getTitle()
                        + "\" vì còn phiếu mượn #" + loan.getLoanId() + " chưa trả.");
            }
        }
        if (!DatabaseOperations.getHoldRequestsByBookId(bookId).isEmpty()) {
            throw new SQLException("Không thể xóa sách \"" + book.getTitle()
                    + "\" vì còn yêu cầu đặt giữ. Hãy hủy các yêu cầu đặt giữ trước.");
        }

        DatabaseOperations.deleteBook(bookId);
    }

    // Update book information
    // Trạng thái mượn do nghiệp vụ mượn/trả quản lý, không cho sửa tay để tránh lệch với bảng phiếu mượn
    public void updateBook(int bookId, String title, String author, String subject, boolean is_issued) throws SQLException {

        requireBookInfo(title, author, subject);
        Book book = DatabaseOperations.getBookById(bookId);
        if (book == null) {
            throw new SQLException("Sách #" + bookId + " không tồn tại.");
        }
        if (book.isIssued() != is_issued) {
            throw new SQLException("Không thể sửa tay trạng thái mượn của sách; "
                    + "trạng thái này chỉ thay đổi khi lập phiếu mượn hoặc nhận trả sách.");
        }

        DatabaseOperations.updateBook(bookId, title.trim(), author.trim(), subject.trim(), book.isIssued());
    }

    private static void requireBookInfo(String title, String author, String subject) throws SQLException {
        if (title == null || title.isBlank() || author == null || author.isBlank()
                || subject == null || subject.isBlank()) {
            throw new SQLException("Tên sách, tác giả và chủ đề không được để trống.");
        }
    }
}
