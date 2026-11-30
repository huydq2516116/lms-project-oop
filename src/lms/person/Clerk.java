package lms.person;

// Các nghiệp vụ mượn/trả/gia hạn/thu phạt dùng chung với Librarian nên nằm ở lớp cha Staff
public class Clerk extends Staff {
	private final int deskNo;
	public Clerk(int id, int deskNo, String userName, String password, String name, String address, String phoneNo, double salary) {
		super(id, userName, password, name, address, phoneNo, salary);
		this.deskNo = deskNo;
	}

	public int getDeskNo() {
		return deskNo;
	}
}
