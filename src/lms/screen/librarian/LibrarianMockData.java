package lms.screen.librarian;

import lms.object.Book;
import lms.screen.staff.StaffMockData;

/**
 * Dữ liệu giả lập cho LibrarianScreen: kế thừa dữ liệu chung của nhân viên và bổ sung quản lý sách (CRUD).
 */
public class LibrarianMockData extends StaffMockData {

	public LibrarianMockData(int librarianId) {
		super(librarianId);
	}

	public synchronized void addMockBook(String title, String author, String subject) {
		mockBooks.add(new Book(nextBookId++, title, author, subject, false));
	}

	public synchronized void updateMockBook(int bookId, String title, String author, String subject, boolean isIssued) {
		for (Book b : mockBooks) {
			if (b.getBookId() == bookId) {
				b.setTitle(title);
				b.setAuthor(author);
				b.setSubject(subject);
				b.setIssued(isIssued);
				return;
			}
		}
	}

	public synchronized void deleteMockBook(int bookId) {
		mockBooks.removeIf(b -> b.getBookId() == bookId);
	}
}
