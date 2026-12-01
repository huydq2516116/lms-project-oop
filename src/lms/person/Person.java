package lms.person;

import java.sql.SQLException;
import java.util.ArrayList;

import lms.database.DatabaseOperations;
import lms.object.Book;

public abstract class Person {
	private final int id;
	private String userName;
	private String password;
	private String name;
	private String address;
	private String phoneNo;

	public Person(int id, String userName, String password, String name, String address, String phoneNo) {
		this.id = id;
		this.userName = userName;
		this.name = name;
		this.password = password;
		this.address = address;
		this.phoneNo = phoneNo;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getPhoneNo() {
		return phoneNo;
	}

	public void setPhoneNo(String phoneNo) {
		this.phoneNo = phoneNo;
	}

	public int getId() {
		return id;
	}

	// Cập nhật thông tin liên hệ của chính mình: lưu DB rồi mới cập nhật đối tượng
	public void updateContactInfo(String newUserName, String newAddress, String newPhoneNo)
			throws SQLException {
		requireValidAccount(newUserName, newPhoneNo, id);
		DatabaseOperations.updatePerson(id, newUserName, newAddress, newPhoneNo);
		this.userName = newUserName;
		this.address = newAddress;
		this.phoneNo = newPhoneNo;
	}

	// ===== Kiểm tra tài khoản dùng chung =====
	// CSDL không có ràng buộc UNIQUE cho user_name nên phải kiểm tra ở tầng này,
	// nếu không hai tài khoản trùng tên sẽ làm đăng nhập/tra cứu hồ sơ bị lẫn.

	/**
	 * Kiểm tra tên đăng nhập (không rỗng, chưa ai dùng) và số điện thoại (nếu có).
	 *
	 * @param selfId id của chính tài khoản đang sửa (0 khi tạo mới) để không tính là trùng với chính mình
	 */
	static void requireValidAccount(String userName, String phoneNo, int selfId) throws SQLException {
		if (userName == null || userName.isBlank()) {
			throw new SQLException("Tên đăng nhập không được để trống.");
		}
		if (phoneNo != null && !phoneNo.isBlank() && !phoneNo.matches("^[0-9+\\-\\s]{8,15}$")) {
			throw new SQLException("Số điện thoại không hợp lệ (chỉ gồm số, 8-15 ký tự).");
		}
		DatabaseOperations.PersonInfo existing = DatabaseOperations.getPersonInfo(userName);
		if (existing != null && existing.id() != selfId) {
			throw new SQLException("Tên đăng nhập \"" + userName + "\" đã tồn tại, hãy chọn tên khác.");
		}
	}

	// ===== Tra cứu sách: mọi vai trò (Borrower, Clerk, Librarian) đều dùng được =====

	public ArrayList<Book> getAllBooks() throws SQLException {
		return DatabaseOperations.getAllBooks();
	}

	public ArrayList<Book> searchByTitle(String title) throws SQLException {
		return DatabaseOperations.getBooksByTitle(title);
	}

	public ArrayList<Book> searchByAuthor(String author) throws SQLException {
		return DatabaseOperations.getBooksByAuthor(author);
	}

	public ArrayList<Book> searchBySubject(String subject) throws SQLException {
		return DatabaseOperations.getBooksBySubject(subject);
	}

}
