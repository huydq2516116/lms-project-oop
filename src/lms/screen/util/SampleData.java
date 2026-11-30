package lms.screen.util;

import java.util.ArrayList;
import java.util.List;

import lms.object.Book;

/**
 * Dữ liệu mẫu và bộ lọc dùng chung cho các lớp *MockData (chế độ demo offline).
 */
public final class SampleData {

	private SampleData() {
	}

	/** Danh sách sách mẫu ban đầu (5 đầu sách). */
	public static List<Book> books() {
		List<Book> list = new ArrayList<>();
		list.add(new Book(101, "Clean Code", "Robert C. Martin", "Software Engineering", false));
		list.add(new Book(102, "Effective Java", "Joshua Bloch", "Java Programming", true));
		list.add(new Book(103, "Design Patterns", "Erich Gamma", "Architecture", false));
		list.add(new Book(104, "Head First Java", "Kathy Sierra", "Java Programming", false));
		list.add(new Book(105, "Introduction to Algorithms", "Thomas H. Cormen", "Algorithms", true));
		return list;
	}

	/** Danh sách độc giả mẫu: mỗi dòng gồm ID, họ tên, username, địa chỉ, số điện thoại. */
	public static List<Object[]> borrowers() {
		List<Object[]> list = new ArrayList<>();
		list.add(new Object[] { 1, "Nguyễn Văn An", "nguyenan", "Hà Nội", "0912345678" });
		list.add(new Object[] { 2, "Trần Thị Bình", "tranbth", "TP HCM", "0987654321" });
		list.add(new Object[] { 3, "Lê Minh Cường", "leminhc", "Đà Nẵng", "0909123456" });
		return list;
	}

	/**
	 * Lọc sách theo chế độ tìm kiếm giống tầng thật: ALL / TITLE / AUTHOR / SUBJECT.
	 */
	public static List<Book> filterBooks(List<Book> source, String mode, String keyword) {
		if ("ALL".equals(mode) || keyword == null || keyword.isBlank()) {
			return new ArrayList<>(source);
		}
		String kw = keyword.trim().toLowerCase();
		List<Book> filtered = new ArrayList<>();
		for (Book b : source) {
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

	/** Lọc độc giả theo tên, username hoặc đúng ID. */
	public static List<Object[]> filterBorrowers(List<Object[]> source, String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return new ArrayList<>(source);
		}
		String kw = keyword.trim().toLowerCase();
		List<Object[]> filtered = new ArrayList<>();
		for (Object[] row : source) {
			if (row[1].toString().toLowerCase().contains(kw)
					|| row[2].toString().toLowerCase().contains(kw)
					|| row[0].toString().equals(kw)) {
				filtered.add(row);
			}
		}
		return filtered;
	}
}
