package lms.person;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

import lms.database.DatabaseOperations;
import lms.object.Book;
import lms.object.HoldRequest;
import lms.object.Loan;

// Clerk và Librarian cùng có các nghiệp vụ mượn/trả/gia hạn/thu phạt (README: Librarian có mọi use case của Clerk)
public abstract class Staff extends Person {
	private double salary;
	protected int employeeId;
	public Staff(int id, String userName, String password, String name, String address, String phoneNo, double salary) {
		super(id, userName, password, name, address, phoneNo);
		this.salary = salary;
		this.employeeId = id;
	}

	public double getSalary() {
		return salary;
	}

	public void setSalary(double salary){
		this.salary = salary;
	}

	// Register a new borrower
    public void registerBorrower(
            String username, String password, String name,
            String address, String phoneNo) throws SQLException {

        if (password == null || password.isBlank()) {
            throw new SQLException("Mật khẩu không được để trống.");
        }
        if (name == null || name.isBlank()) {
            throw new SQLException("Họ tên không được để trống.");
        }
        requireValidAccount(username, phoneNo, 0);

        DatabaseOperations.createPerson(
            username, password, name, address, phoneNo, "borrower"
        );
    }

    // Ném lỗi nếu id không thuộc một độc giả (tránh lập phiếu/sửa hồ sơ cho id không tồn tại hoặc cho nhân viên)
    private static void requireBorrower(int borrowerId) throws SQLException {
        for (Object[] row : DatabaseOperations.searchBorrowers(String.valueOf(borrowerId))) {
            if ((int) row[0] == borrowerId) {
                return;
            }
        }
        throw new SQLException("Độc giả #" + borrowerId + " không tồn tại.");
    }

    // Yêu cầu đặt giữ đứng đầu hàng đợi của một cuốn sách (đặt trước nhất), null nếu không ai đặt giữ
    private static HoldRequest firstInQueue(int bookId) throws SQLException {
        HoldRequest head = null;
        for (HoldRequest hr : DatabaseOperations.getHoldRequestsByBookId(bookId)) {
            if (head == null || hr.getHoldRequestId() < head.getHoldRequestId()) {
                head = hr;
            }
        }
        return head;
    }

	// Update borrower's personal information
    public void updateBorrower(Borrower borrower)
            throws SQLException {

        if (borrower == null) {
            throw new IllegalArgumentException(
                "Borrower cannot be null."
            );
        }

        requireBorrower(borrower.getId());
        requireValidAccount(borrower.getUserName(), borrower.getPhoneNo(), borrower.getId());

        DatabaseOperations.updatePerson(
            borrower.getId(),
            borrower.getUserName(),
            borrower.getAddress(),
            borrower.getPhoneNo()
        );
    }

    // Update a borrower's contact info when only the borrower id is known (e.g. from a table row)
    public void updateBorrowerContact(int borrowerId, String userName, String address, String phoneNo)
            throws SQLException {

        requireBorrower(borrowerId);
        requireValidAccount(userName, phoneNo, borrowerId);
        DatabaseOperations.updatePerson(borrowerId, userName, address, phoneNo);
    }

    // Search borrowers by name, username or id (empty keyword = all)
    public ArrayList<Object[]> searchBorrowers(String keyword) throws SQLException {
        return DatabaseOperations.searchBorrowers(keyword);
    }

    // ===== Mượn / trả / gia hạn / thu phạt =====

    // Check out an item for a borrower
    // Chỉ cho mượn khi độc giả tồn tại, sách có sẵn và (nếu có hàng đợi đặt giữ) độc giả đứng đầu hàng đợi
    public void checkOut(int borrowerId, int bookId) throws SQLException {

        requireBorrower(borrowerId);
        Book book = DatabaseOperations.getBookById(bookId);
        if (book == null) {
            throw new SQLException("Sách #" + bookId + " không tồn tại.");
        }
        if (book.isIssued()) {
            throw new SQLException("Sách #" + bookId + " đang được mượn.");
        }

        HoldRequest head = firstInQueue(bookId);
        if (head == null) {
            DatabaseOperations.createLoan(bookId, borrowerId, this.employeeId);
        } else if (head.getBorrowerId() == borrowerId) {
            // Độc giả đã đặt giữ trước: lập phiếu và xóa yêu cầu đặt giữ trong cùng một transaction
            DatabaseOperations.fulfillHoldRequest(head.getHoldRequestId(), bookId, borrowerId, this.employeeId);
        } else {
            throw new SQLException("Sách #" + bookId + " đang được giữ cho độc giả #" + head.getBorrowerId()
                    + " (đặt giữ trước). Hãy xử lý yêu cầu đặt giữ đó trước.");
        }
    }

    // Check in a returned item
    public void checkIn(int loanId) throws SQLException {

        Date returnDate = Date.valueOf(LocalDate.now());

        DatabaseOperations.updateLoanReturnDate(
            loanId, returnDate, employeeId
        );
    }

    // Renew an item's loan (đặt thẳng hạn trả mới)
    public void renewLoan(int loanId, Date newDueDate) throws SQLException {

        if (newDueDate == null) {
            throw new IllegalArgumentException(
                "Due date cannot be null."
            );
        }
        Loan current = DatabaseOperations.getLoanById(loanId);
        if (current == null) {
            throw new SQLException("Phiếu mượn #" + loanId + " không tồn tại.");
        }
        if (current.isReturned()) {
            throw new SQLException("Phiếu mượn #" + loanId + " đã được trả, không thể gia hạn.");
        }
        if (newDueDate.toLocalDate().isBefore(LocalDate.now())) {
            throw new SQLException("Hạn trả mới không được ở trong quá khứ.");
        }

        DatabaseOperations.updateLoanDueDate(
            loanId, newDueDate
        );
    }

    // Renew an item's loan thêm một số ngày; chỉ gia hạn phiếu chưa trả và chưa quá hạn
    public Date renewLoan(Loan loan, int extraDays) throws SQLException {

        if (loan == null) {
            throw new IllegalArgumentException("Loan cannot be null.");
        }
        if (extraDays <= 0) {
            throw new SQLException("Số ngày gia hạn phải lớn hơn 0.");
        }
        // Đọc lại phiếu mới nhất từ DB, tránh dùng dữ liệu cũ trên màn hình
        Loan current = DatabaseOperations.getLoanById(loan.getLoanId());
        if (current == null) {
            throw new SQLException("Phiếu mượn #" + loan.getLoanId() + " không tồn tại.");
        }
        if (current.isReturned()) {
            throw new SQLException("Phiếu mượn #" + current.getLoanId() + " đã được trả, không thể gia hạn.");
        }
        if (current.isOverdue()) {
            throw new SQLException("Phiếu mượn #" + current.getLoanId()
                    + " đã quá hạn, hãy nhận trả sách và thu tiền phạt thay vì gia hạn.");
        }
        if (firstInQueue(current.getBookId()) != null) {
            throw new SQLException("Sách #" + current.getBookId()
                    + " đang có độc giả đặt giữ, không thể gia hạn để nhường sách cho người đặt giữ.");
        }

        Date newDueDate = new Date(current.calculateRenewedDueDate(extraDays).getTime());
        DatabaseOperations.updateLoanDueDate(current.getLoanId(), newDueDate);
        return newDueDate;
    }

    // Record that a fine has been paid
    // Chỉ thu phạt khi phiếu tồn tại, đã trả sách, có tiền phạt và chưa thanh toán
    public void recordFinePayment(int loanId) throws SQLException {

        Loan loan = DatabaseOperations.getLoanById(loanId);
        if (loan == null) {
            throw new SQLException("Phiếu mượn #" + loanId + " không tồn tại.");
        }
        if (loan.isFinePaid()) {
            throw new SQLException("Phiếu mượn #" + loanId + " đã thanh toán phạt rồi.");
        }
        if (loan.calculateFine() <= 0) {
            throw new SQLException("Phiếu mượn #" + loanId + " không có tiền phạt.");
        }
        if (!loan.isReturned()) {
            throw new SQLException("Phiếu mượn #" + loanId + " chưa được trả, hãy nhận trả sách trước khi thu phạt.");
        }
        DatabaseOperations.updateFineStatus(loanId);
    }

    // Biến một yêu cầu đặt giữ thành phiếu mượn (cùng một transaction: lập phiếu + xóa yêu cầu)
    public void fulfillHold(HoldRequest request) throws SQLException {

        if (request == null) {
            throw new IllegalArgumentException("Hold request cannot be null.");
        }
        // Chỉ người đặt giữ trước nhất mới được lập phiếu cho sách này
        HoldRequest head = firstInQueue(request.getBookId());
        if (head != null && head.getHoldRequestId() != request.getHoldRequestId()) {
            throw new SQLException("Yêu cầu đặt giữ #" + request.getHoldRequestId()
                    + " chưa đến lượt: độc giả #" + head.getBorrowerId() + " đã đặt giữ cuốn này trước.");
        }
        DatabaseOperations.fulfillHoldRequest(
            request.getHoldRequestId(), request.getBookId(), request.getBorrowerId(), this.employeeId
        );
    }

    // Cancel a hold request
    public void cancelHoldRequest(int holdRequestId) throws SQLException {
        boolean exists = DatabaseOperations.getAllHoldRequests().stream()
                .anyMatch(hr -> hr.getHoldRequestId() == holdRequestId);
        if (!exists) {
            throw new SQLException("Yêu cầu đặt giữ #" + holdRequestId + " không còn tồn tại.");
        }
        DatabaseOperations.deleteHoldRequest(holdRequestId);
    }

    // ===== Danh sách toàn hệ thống phục vụ nhân viên =====

    public ArrayList<Loan> getAllLoans() throws SQLException {
        return DatabaseOperations.getAllLoans();
    }

    public ArrayList<HoldRequest> getAllHoldRequests() throws SQLException {
        return DatabaseOperations.getAllHoldRequests();
    }

}
