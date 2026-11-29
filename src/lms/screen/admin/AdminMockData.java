package lms.screen.admin;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lms.object.Book;
import lms.object.HoldRequest;
import lms.object.Loan;

/**
 * Cung cấp dữ liệu giả lập (Mock Data) phục vụ chế độ demoMode khi chạy thử AdministratorScreen độc lập.
 */
public class AdminMockData {

	/**
	 * Bản ghi thông tin nhân viên phục vụ hiển thị trong ManageStaffPanel.
	 */
	public record StaffItem(
			int id,
			String name,
			String userName,
			String role,
			double salary,
			int deskOrOfficeNo,
			String address,
			String phoneNo) {
	}

	private final List<StaffItem> mockStaff;
	private final List<Book> mockBooks;
	private final List<Loan> mockLoans;
	private final List<Object[]> mockBorrowers;
	private final List<HoldRequest> mockHoldRequests;

	private int nextStaffId = 10;

	public AdminMockData() {
		this.mockStaff = new ArrayList<>(createInitialStaff());
		this.mockBooks = new ArrayList<>(createInitialBooks());
		this.mockLoans = new ArrayList<>(createInitialLoans());
		this.mockBorrowers = new ArrayList<>(createInitialBorrowers());
		this.mockHoldRequests = new ArrayList<>(createInitialHoldRequests());
	}

	private List<StaffItem> createInitialStaff() {
		List<StaffItem> list = new ArrayList<>();
		list.add(new StaffItem(2, "Trần Thị Minh", "clerk01", "clerk", 8500000, 1,
				"15 Hai Bà Trưng, Hà Nội", "0987654321"));
		list.add(new StaffItem(4, "Nguyễn Hoàng Nam", "clerk02", "clerk", 8800000, 2,
				"42 Cầu Giấy, Hà Nội", "0911223344"));
		list.add(new StaffItem(3, "Phạm Thu Hà", "librarian01", "librarian", 12000000, 101,
				"25 Lý Thường Kiệt, Hà Nội", "0901234567"));
		list.add(new StaffItem(5, "Lê Quang Huy", "librarian02", "librarian", 12500000, 102,
				"88 Trần Phú, Hà Nội", "0934567890"));
		return list;
	}

	private List<Book> createInitialBooks() {
		List<Book> list = new ArrayList<>();
		list.add(new Book(101, "Clean Code", "Robert C. Martin", "Software Engineering", false));
		list.add(new Book(102, "Effective Java", "Joshua Bloch", "Java Programming", true));
		list.add(new Book(103, "Design Patterns", "Erich Gamma", "Architecture", false));
		list.add(new Book(104, "Head First Java", "Kathy Sierra", "Java Programming", false));
		list.add(new Book(105, "Introduction to Algorithms", "Thomas H. Cormen", "Algorithms", true));
		list.add(new Book(106, "Refactoring", "Martin Fowler", "Software Engineering", true));
		return list;
	}

	private List<Loan> createInitialLoans() {
		List<Loan> list = new ArrayList<>();
		long dayMs = 86_400_000L;
		Date now = new Date();
		list.add(new Loan(501, new Date(now.getTime() - 5 * dayMs), null, false,
				102, 1, 2, 0, new Date(now.getTime() + 9 * dayMs)));
		list.add(new Loan(502, new Date(now.getTime() - 25 * dayMs),
				new Date(now.getTime() - 12 * dayMs), true, 101, 2, 2, 3,
				new Date(now.getTime() - 10 * dayMs)));
		list.add(new Loan(503, new Date(now.getTime() - 35 * dayMs), null, false,
				105, 3, 4, 0, new Date(now.getTime() - 5 * dayMs)));
		list.add(new Loan(504, new Date(now.getTime() - 10 * dayMs), null, false,
				106, 4, 3, 0, new Date(now.getTime() + 20 * dayMs)));
		list.add(new Loan(505, new Date(now.getTime() - 40 * dayMs),
				new Date(now.getTime() - 15 * dayMs), false, 103, 1, 2, 2,
				new Date(now.getTime() - 20 * dayMs)));
		return list;
	}

	private List<Object[]> createInitialBorrowers() {
		List<Object[]> list = new ArrayList<>();
		list.add(new Object[] { 1, "Nguyễn Văn An", "nguyenan", "Hà Nội", "0912345678" });
		list.add(new Object[] { 2, "Trần Thị Bình", "tranbth", "TP HCM", "0987654321" });
		list.add(new Object[] { 3, "Lê Minh Cường", "leminhc", "Đà Nẵng", "0909123456" });
		list.add(new Object[] { 4, "Hoàng Thị Dung", "hoangdung", "Hải Phòng", "0977889900" });
		return list;
	}

	private List<HoldRequest> createInitialHoldRequests() {
		List<HoldRequest> list = new ArrayList<>();
		list.add(new HoldRequest(102, new Date(), 2, 301));
		list.add(new HoldRequest(105, new Date(), 4, 302));
		return list;
	}

	// =========================================================================
	// NHÂN VIÊN (CLERK & LIBRARIAN)
	// =========================================================================

	public synchronized List<StaffItem> getMockStaff(String roleFilter, String keyword) {
		String roleLower = roleFilter != null ? roleFilter.trim().toLowerCase() : "all";
		String kw = keyword != null ? keyword.trim().toLowerCase() : "";
		List<StaffItem> result = new ArrayList<>();
		for (StaffItem item : mockStaff) {
			if (!"all".equals(roleLower) && !"tất cả".equals(roleLower)
					&& !item.role().equalsIgnoreCase(roleLower)) {
				continue;
			}
			if (!kw.isEmpty()) {
				boolean match = item.userName().toLowerCase().contains(kw)
						|| item.name().toLowerCase().contains(kw)
						|| String.valueOf(item.id()).equals(kw);
				if (!match) {
					continue;
				}
			}
			result.add(item);
		}
		return result;
	}

	public synchronized void addMockStaff(String username, String name, String address, String phone,
			String role, double salary, int deskOrOfficeNo) {
		mockStaff.add(new StaffItem(
				nextStaffId++, name, username, role.toLowerCase(),
				salary, deskOrOfficeNo, address, phone));
	}

	public synchronized void updateMockStaffContact(int id, String newUsername, String newAddress, String newPhone) {
		for (int i = 0; i < mockStaff.size(); i++) {
			StaffItem old = mockStaff.get(i);
			if (old.id() == id) {
				mockStaff.set(i, new StaffItem(
						old.id(), old.name(), newUsername, old.role(),
						old.salary(), old.deskOrOfficeNo(), newAddress, newPhone));
				return;
			}
		}
	}

	// =========================================================================
	// SÁCH, PHIẾU MƯỢN, ĐỘC GIẢ, ĐẶT GIỮ
	// =========================================================================

	public synchronized List<Book> getAllMockBooks() {
		return new ArrayList<>(mockBooks);
	}

	public synchronized List<Book> filterMockBooks(String mode, String keyword) {
		if ("ALL".equals(mode) || keyword == null || keyword.isBlank()) {
			return new ArrayList<>(mockBooks);
		}
		String kw = keyword.trim().toLowerCase();
		List<Book> filtered = new ArrayList<>();
		for (Book b : mockBooks) {
			boolean match = switch (mode) {
				case "TITLE" -> b.getTitle().toLowerCase().contains(kw);
				case "AUTHOR" -> b.getAuthor().toLowerCase().contains(kw);
				case "SUBJECT" -> b.getSubject().toLowerCase().contains(kw);
				default -> false;
			};
			if (match) {
				filtered.add(b);
			}
		}
		return filtered;
	}

	public synchronized List<Loan> getAllMockLoans() {
		return new ArrayList<>(mockLoans);
	}

	public synchronized List<Object[]> getAllMockBorrowers() {
		return new ArrayList<>(mockBorrowers);
	}

	public synchronized List<HoldRequest> getAllMockHoldRequests() {
		return new ArrayList<>(mockHoldRequests);
	}
}
