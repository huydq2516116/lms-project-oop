package lms.screen.staff;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lms.object.Book;
import lms.object.HoldRequest;
import lms.object.Loan;
import lms.screen.util.SampleData;

/**
 * Dữ liệu giả lập (Mock Data) cho chế độ demo của nhân viên: sách, phiếu mượn, đặt giữ, độc giả.
 * Clerk dùng trực tiếp lớp này; Librarian kế thừa và bổ sung thao tác quản lý sách.
 */
public class StaffMockData {

	private final int staffId;
	protected final List<Book> mockBooks;
	private final List<Loan> mockLoans;
	private final List<HoldRequest> mockHoldRequests;
	private final List<Object[]> mockBorrowers;

	protected int nextBookId = 106;
	private int nextLoanId = 510;
	private int nextBorrowerId = 4;

	public StaffMockData(int staffId) {
		this.staffId = staffId;
		this.mockBooks = SampleData.books();
		this.mockLoans = new ArrayList<>(createInitialLoans());
		this.mockHoldRequests = new ArrayList<>();
		this.mockHoldRequests.add(new HoldRequest(103, new Date(), 1, 301));
		this.mockHoldRequests.add(new HoldRequest(104, new Date(), 2, 302));
		this.mockBorrowers = SampleData.borrowers();
	}

	private List<Loan> createInitialLoans() {
		List<Loan> list = new ArrayList<>();
		long dayMs = 86_400_000L;
		Date now = new Date();
		list.add(new Loan(501, new Date(now.getTime() - 5 * dayMs), null, false,
				102, 1, staffId, 0, new Date(now.getTime() + 9 * dayMs)));
		list.add(new Loan(502, new Date(now.getTime() - 20 * dayMs),
				new Date(now.getTime() - 12 * dayMs), true, 101, 2, staffId, staffId,
				new Date(now.getTime() - 6 * dayMs)));
		list.add(new Loan(503, new Date(now.getTime() - 30 * dayMs), null, false,
				105, 3, staffId, 0, new Date(now.getTime() - 16 * dayMs)));
		return list;
	}

	// =========================================================================
	// SÁCH (TÌM KIẾM)
	// =========================================================================

	public synchronized List<Book> getAllMockBooks() {
		return new ArrayList<>(mockBooks);
	}

	// =========================================================================
	// PHIẾU MƯỢN
	// =========================================================================

	public synchronized List<Loan> getAllMockLoans() {
		return new ArrayList<>(mockLoans);
	}

	// Cùng quy tắc với Staff.checkOut: độc giả phải tồn tại, sách phải có sẵn và đúng lượt trong hàng đợi đặt giữ
	public synchronized void addMockLoan(int bookId, int borrowerId) throws SQLException {
		boolean borrowerExists = mockBorrowers.stream().anyMatch(row -> (int) row[0] == borrowerId);
		if (!borrowerExists) {
			throw new SQLException("Độc giả #" + borrowerId + " không tồn tại.");
		}
		Book target = mockBooks.stream().filter(b -> b.getBookId() == bookId).findFirst().orElse(null);
		if (target == null) {
			throw new SQLException("Sách #" + bookId + " không tồn tại.");
		}
		if (target.isIssued()) {
			throw new SQLException("Sách #" + bookId + " đang được mượn.");
		}
		HoldRequest head = mockHoldRequests.stream().filter(h -> h.getBookId() == bookId)
				.min((a, b) -> Integer.compare(a.getHoldRequestId(), b.getHoldRequestId())).orElse(null);
		if (head != null && head.getBorrowerId() != borrowerId) {
			throw new SQLException("Sách #" + bookId + " đang được giữ cho độc giả #" + head.getBorrowerId()
					+ " (đặt giữ trước). Hãy xử lý yêu cầu đặt giữ đó trước.");
		}

		Date now = new Date();
		Date dueDate = new Date(now.getTime() + 30 * 86_400_000L); // cùng 30 ngày như DatabaseOperations
		mockLoans.add(new Loan(nextLoanId++, now, null, false,
				bookId, borrowerId, staffId, 0, dueDate));
		target.setIssued(true);
		// Độc giả đứng đầu hàng đợi mượn trực tiếp thì yêu cầu đặt giữ của họ được xóa theo
		if (head != null) {
			mockHoldRequests.remove(head);
		}
	}

	public synchronized void returnMockLoan(int loanId) {
		for (int i = 0; i < mockLoans.size(); i++) {
			Loan old = mockLoans.get(i);
			if (old.getLoanId() == loanId) {
				Loan updated = new Loan(old.getLoanId(), old.getIssuedDate(), new Date(),
						old.isFinePaid(), old.getBookId(), old.getBorrowerId(),
						old.getIssuerId(), staffId, old.getDueDate());
				mockLoans.set(i, updated);
				for (Book b : mockBooks) {
					if (b.getBookId() == old.getBookId()) {
						b.setIssued(false);
						break;
					}
				}
				return;
			}
		}
	}

	// Gia hạn phiếu mượn thêm một số ngày (cùng quy tắc tính hạn với Loan)
	public synchronized void renewMockLoan(int loanId, int extraDays) {
		for (int i = 0; i < mockLoans.size(); i++) {
			Loan old = mockLoans.get(i);
			if (old.getLoanId() == loanId) {
				Loan updated = new Loan(old.getLoanId(), old.getIssuedDate(), old.getDateReturned(),
						old.isFinePaid(), old.getBookId(), old.getBorrowerId(),
						old.getIssuerId(), old.getReceiverId(), old.calculateRenewedDueDate(extraDays));
				mockLoans.set(i, updated);
				return;
			}
		}
	}

	public synchronized void payFineMockLoan(int loanId) {
		for (int i = 0; i < mockLoans.size(); i++) {
			Loan old = mockLoans.get(i);
			if (old.getLoanId() == loanId) {
				Loan updated = new Loan(old.getLoanId(), old.getIssuedDate(), old.getDateReturned(),
						true, old.getBookId(), old.getBorrowerId(),
						old.getIssuerId(), old.getReceiverId(), old.getDueDate());
				mockLoans.set(i, updated);
				return;
			}
		}
	}

	// =========================================================================
	// YÊU CẦU ĐẶT GIỮ & ĐỘC GIẢ
	// =========================================================================

	public synchronized List<HoldRequest> getAllMockHoldRequests() {
		return new ArrayList<>(mockHoldRequests);
	}

	public synchronized void removeMockHoldRequest(int index) {
		if (index >= 0 && index < mockHoldRequests.size()) {
			mockHoldRequests.remove(index);
		}
	}

	public synchronized List<Object[]> getAllMockBorrowers() {
		return new ArrayList<>(mockBorrowers);
	}

	public synchronized void addMockBorrower(String name, String username, String address, String phone)
			throws SQLException {
		requireUsernameFree(username, -1);
		mockBorrowers.add(new Object[] { nextBorrowerId++, name, username, address, phone });
	}

	public synchronized void updateMockBorrower(int id, String username, String address, String phone)
			throws SQLException {
		requireUsernameFree(username, id);
		for (Object[] row : mockBorrowers) {
			if ((int) row[0] == id) {
				row[2] = username;
				row[3] = address;
				row[4] = phone;
				return;
			}
		}
	}

	private void requireUsernameFree(String username, int selfId) throws SQLException {
		for (Object[] row : mockBorrowers) {
			if (username.equals(row[2]) && (int) row[0] != selfId) {
				throw new SQLException("Tên đăng nhập \"" + username + "\" đã tồn tại, hãy chọn tên khác.");
			}
		}
	}
}
