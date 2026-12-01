package lms.screen.util;

import lms.object.Loan;

/**
 * Cách hiển thị thống nhất trạng thái / tiền phạt của một phiếu mượn trên mọi màn hình,
 * dựa hoàn toàn vào nghiệp vụ trong {@link Loan} (quá hạn, số ngày trễ, tiền phạt).
 */
public final class LoanView {

	private LoanView() {
	}

	/** Đã trả / Quá hạn (chưa trả mà trễ hạn) / Đang mượn. */
	public static String status(Loan l) {
		if (l.isReturned()) {
			return "Đã trả";
		}
		return l.isOverdue() ? "Quá hạn" : "Đang mượn";
	}

	/** Ngày trả dạng dd/MM/yyyy, hoặc "Chưa trả". */
	public static String returnedDate(Loan l) {
		return l.isReturned() ? UITheme.formatDate(l.getDateReturned()) : "Chưa trả";
	}

	/** Số tiền phạt dạng 80.000 đ, hoặc "-" nếu không có phạt. */
	public static String fineAmount(Loan l) {
		double fine = l.calculateFine();
		return fine > 0 ? UITheme.formatMoney(fine) : "-";
	}

	/** Không phạt / Chưa thanh toán / Đã thanh toán. Phiếu không bị phạt thì không bao giờ là "Chưa thanh toán". */
	public static String fineStatus(Loan l) {
		if (l.calculateFine() <= 0) {
			return "Không phạt";
		}
		return l.isFinePaid() ? "Đã thanh toán" : "Chưa thanh toán";
	}
}
