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
		DatabaseOperations.updatePerson(id, newUserName, newAddress, newPhoneNo);
		this.userName = newUserName;
		this.address = newAddress;
		this.phoneNo = newPhoneNo;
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
