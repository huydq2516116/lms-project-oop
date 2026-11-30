package lms.screen.staff;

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

	public synchronized List<Book> filterMockBooks(String mode, String keyword) {
		return SampleData.filterBooks(mockBooks, mode, keyword);
	}

	// =========================================================================
	// PHIẾU MƯỢN
	// =========================================================================

	public synchronized List<Loan> getAllMockLoans() {
		return new ArrayList<>(mockLoans);
	}

	public synchronized void addMockLoan(int bookId, int borrowerId) {
		Date now = new Date();
		Date dueDate = new Date(now.getTime() + 14 * 86_400_000L);
		mockLoans.add(new Loan(nextLoanId++, now, null, false,
				bookId, borrowerId, staffId, 0, dueDate));
		for (Book b : mockBooks) {
			if (b.getBookId() == bookId) {
				b.setIssued(true);
				break;
			}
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

	public synchronized List<Object[]> searchMockBorrowers(String keyword) {
		return SampleData.filterBorrowers(mockBorrowers, keyword);
	}

	public synchronized void addMockBorrower(String name, String username, String address, String phone) {
		mockBorrowers.add(new Object[] { nextBorrowerId++, name, username, address, phone });
	}

	public synchronized void updateMockBorrower(int id, String username, String address, String phone) {
		for (Object[] row : mockBorrowers) {
			if ((int) row[0] == id) {
				row[2] = username;
				row[3] = address;
				row[4] = phone;
				return;
			}
		}
	}
}
