package lms.object;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

public class Loan {
    // Tiền phạt cho mỗi ngày trả trễ (VND). Cả nhóm cần thống nhất mức này.
    public static final double FINE_PER_DAY = 5000;

    private final int loanId;
    private final Date issuedDate;
    private Date dateReturned;
    private boolean finePaid;
    private final int bookId;
    private final int borrowerId;
    private final int issuerId;
    private int receiverId;
    private final Date dueDate;

    public Loan(int loanId, Date issuedDate, Date dateReturned, boolean finePaid, int bookId, int borrowerId,
            int issuerId, int receiverId, Date dueDate) {
        this.loanId = loanId;
        this.issuedDate = issuedDate;
        this.dateReturned = dateReturned;
        this.finePaid = finePaid;
        this.bookId = bookId;
        this.borrowerId = borrowerId;
        this.issuerId = issuerId;
        this.receiverId = receiverId;
        this.dueDate = dueDate;
    }

    public int getLoanId() {
        return loanId;
    }

    public Date getIssuedDate() {
        return issuedDate;
    }

    public Date getDateReturned() {
        return dateReturned;
    }

    public boolean isFinePaid() {
        return finePaid;
    }

    public int getBookId() {
        return bookId;
    }

    public int getBorrowerId() {
        return borrowerId;
    }

    public int getIssuerId() {
        return issuerId;
    }

    public int getReceiverId() {
        return receiverId;
    }

    public void setDateReturned(Date dateReturned) {
        this.dateReturned = dateReturned;
    }

    public void setFinePaid(boolean finePaid) {
        this.finePaid = finePaid;
    }

    public void setReceiverId(int receiverId) {
        this.receiverId = receiverId;
    }

    public Date getDueDate() {
        return dueDate;
    }

    // ===== Nghiệp vụ mượn/trả: quá hạn, tiền phạt, gia hạn =====

    /** Sách đã được trả hay chưa. */
    public boolean isReturned() {
        return dateReturned != null;
    }

    /**
     * Số ngày trễ hạn. Nếu đã trả thì tính đến ngày trả, nếu chưa trả thì tính đến hôm nay.
     * Trả đúng hạn hoặc chưa tới hạn thì bằng 0.
     */
    public long getOverdueDays() {
        if (dueDate == null) {
            return 0;
        }
        Date reference = dateReturned != null ? dateReturned : new Date();
        long days = ChronoUnit.DAYS.between(toLocalDate(dueDate), toLocalDate(reference));
        return Math.max(days, 0);
    }

    /** Phiếu đang bị trễ hạn (hoặc đã trả trễ). */
    public boolean isOverdue() {
        return getOverdueDays() > 0;
    }

    /** Tiền phạt tính theo số ngày trễ. */
    public double calculateFine() {
        return getOverdueDays() * FINE_PER_DAY;
    }

    /** Còn tiền phạt chưa thanh toán. */
    public boolean isFineDue() {
        return !finePaid && calculateFine() > 0;
    }

    /**
     * Tính hạn trả mới khi gia hạn thêm một số ngày.
     * Tính từ hạn hiện tại (hoặc từ hôm nay nếu hạn hiện tại đã qua).
     */
    public Date calculateRenewedDueDate(int extraDays) {
        LocalDate base = dueDate != null ? toLocalDate(dueDate) : LocalDate.now();
        LocalDate today = LocalDate.now();
        if (base.isBefore(today)) {
            base = today;
        }
        return java.sql.Date.valueOf(base.plusDays(extraDays));
    }

    private static LocalDate toLocalDate(Date date) {
        // Không dùng Date.toInstant() vì java.sql.Date không hỗ trợ
        return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
