package lms.screen.clerk;

import java.util.List;

import lms.object.Loan;
import lms.person.Clerk;
import lms.screen.staff.StaffCirculationPanel;
import lms.screen.staff.StaffMockData;
import lms.screen.staff.StaffViewListener;
import lms.screen.util.StatRow;
import lms.screen.util.StatRow.Stat;
import lms.screen.util.UITheme;

/**
 * Panel Quản lý Mượn & Trả sách của Clerk: kế thừa nghiệp vụ mượn/trả chung và hiển thị thêm
 * 3 thẻ thống kê nhanh (đang cho mượn, quá hạn / chưa đóng phạt, đặt giữ chờ xử lý).
 */
public final class ClerkCirculationPanel extends StaffCirculationPanel {
	private static final long serialVersionUID = 1L;

	private final StatRow stats = new StatRow(
			new Stat("Đang cho mượn", UITheme.PRIMARY_COLOR),
			new Stat("Quá hạn / Chưa đóng phạt", UITheme.DANGER_COLOR),
			new Stat("Đặt giữ chờ xử lý", UITheme.WARNING_COLOR));

	public ClerkCirculationPanel(Clerk clerk, boolean demoMode, StaffMockData mockData,
			StaffViewListener listener) {
		super(clerk, demoMode, mockData, listener);
		setTopExtras(stats);
	}

	/** Cập nhật thẻ "Đặt giữ chờ xử lý" (được màn hình chính gọi khi danh sách đặt giữ thay đổi). */
	public void updatePendingHoldsCount(int count) {
		stats.setValue(2, count);
	}

	@Override
	protected void onLoansLoaded(List<Loan> loans) {
		// Đang cho mượn = chưa trả
		int active = (int) loans.stream().filter(l -> !l.isReturned()).count();
		// Quá hạn / chưa đóng phạt = có tiền phạt phát sinh (trễ hạn) mà chưa thanh toán
		int overdue = (int) loans.stream().filter(Loan::isFineDue).count();
		stats.setValue(0, active);
		stats.setValue(1, overdue);
	}
}
