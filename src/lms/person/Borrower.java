package lms.person;

import java.sql.SQLException;
import java.util.ArrayList;

import lms.database.DatabaseOperations;
import lms.object.Book;
import lms.object.HoldRequest;
import lms.object.Loan;

public class Borrower extends Person {

	private int borrowerId;

	public Borrower(int id, String userName, String password, String name, String address, String phoneNo) {
		super(id, userName, password, name, address, phoneNo);
		this.borrowerId = id;
	}

	// Tra cứu sách (searchByTitle/Author/Subject, getAllBooks) được kế thừa từ Person

    // Place a hold request on a book
    // Chỉ cho đặt giữ khi sách đang được người khác mượn và borrower chưa đặt giữ/đang mượn sách này
    public void placeHold(Book book) throws SQLException {
        if (book == null) {
            throw new IllegalArgumentException(
                "Book cannot be null."
            );
        }

        // Đọc lại trạng thái mới nhất từ DB, tránh dùng dữ liệu cũ trên màn hình
        Book current = DatabaseOperations.getBookById(book.getBookId());
        if (current == null) {
            throw new SQLException("Sách #" + book.getBookId() + " không tồn tại.");
        }
        if (!current.isIssued()) {
            throw new SQLException("Sách \"" + current.getTitle()
                    + "\" đang có sẵn, bạn có thể mượn trực tiếp tại quầy thay vì đặt giữ.");
        }
        for (HoldRequest hr : DatabaseOperations.getHoldRequestsByBorrowerId(borrowerId)) {
            if (hr.getBookId() == current.getBookId()) {
                throw new SQLException("Bạn đã đặt giữ cuốn sách này rồi.");
            }
        }
        for (Loan loan : DatabaseOperations.getLoansByBorrowerId(borrowerId)) {
            if (loan.getBookId() == current.getBookId() && !loan.isReturned()) {
                throw new SQLException("Bạn đang mượn cuốn sách này rồi.");
            }
        }

        DatabaseOperations.createHoldRequest(
            borrowerId, book.getBookId()
        );
    }

    // Get hold requests belonging to this borrower
    public ArrayList<HoldRequest> getHoldRequests() throws SQLException {
        return DatabaseOperations.getHoldRequestsByBorrowerId(borrowerId);
    }

    // Cancel one of this borrower's hold requests
    // Chỉ hủy được yêu cầu của chính mình (và yêu cầu đó phải còn tồn tại)
    public void cancelHold(int holdRequestId) throws SQLException {
        boolean owned = DatabaseOperations.getHoldRequestsByBorrowerId(borrowerId).stream()
                .anyMatch(hr -> hr.getHoldRequestId() == holdRequestId);
        if (!owned) {
            throw new SQLException("Yêu cầu đặt giữ #" + holdRequestId
                    + " không tồn tại hoặc không thuộc về bạn.");
        }
        DatabaseOperations.deleteHoldRequest(holdRequestId);
    }

    // Get books currently borrowed by this borrower
    public ArrayList<Book> getBorrowedBooks() throws SQLException {
        return DatabaseOperations.getBooksBorrowedByBorrower(
            borrowerId
        );
    }

    // Get loan records belonging to this borrower
    public ArrayList<Loan> getLoans() throws SQLException {
        return DatabaseOperations.getLoansByBorrowerId(
            borrowerId
        );
    }

}
