package lms.person;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

import lms.database.DatabaseOperations;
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

        DatabaseOperations.createPerson(
            username, password, name, address, phoneNo, "borrower"
        );
    }

	// Update borrower's personal information
    public void updateBorrower(Borrower borrower)
            throws SQLException {

        if (borrower == null) {
            throw new IllegalArgumentException(
                "Borrower cannot be null."
            );
        }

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

        DatabaseOperations.updatePerson(borrowerId, userName, address, phoneNo);
    }

    // Search borrowers by name, username or id (empty keyword = all)
    public ArrayList<Object[]> searchBorrowers(String keyword) throws SQLException {
        return DatabaseOperations.searchBorrowers(keyword);
    }

    // ===== Mượn / trả / gia hạn / thu phạt =====

    // Check out an item for a borrower
    public void checkOut(int borrowerId, int bookId) throws SQLException {

        DatabaseOperations.createLoan(bookId, borrowerId, this.employeeId);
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
        if (loan.isReturned()) {
            throw new SQLException("Phiếu mượn #" + loan.getLoanId() + " đã được trả, không thể gia hạn.");
        }
        if (loan.isOverdue()) {
            throw new SQLException("Phiếu mượn #" + loan.getLoanId()
                    + " đã quá hạn, hãy nhận trả sách và thu tiền phạt thay vì gia hạn.");
        }

        Date newDueDate = new Date(loan.calculateRenewedDueDate(extraDays).getTime());
        DatabaseOperations.updateLoanDueDate(loan.getLoanId(), newDueDate);
        return newDueDate;
    }

    // Record that a fine has been paid
    public void recordFinePayment(int loanId) throws SQLException {

        DatabaseOperations.updateFineStatus(loanId);
    }

    // Biến một yêu cầu đặt giữ thành phiếu mượn (cùng một transaction: lập phiếu + xóa yêu cầu)
    public void fulfillHold(HoldRequest request) throws SQLException {

        if (request == null) {
            throw new IllegalArgumentException("Hold request cannot be null.");
        }
        DatabaseOperations.fulfillHoldRequest(
            request.getHoldRequestId(), request.getBookId(), request.getBorrowerId(), this.employeeId
        );
    }

    // Cancel a hold request
    public void cancelHoldRequest(int holdRequestId) throws SQLException {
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
