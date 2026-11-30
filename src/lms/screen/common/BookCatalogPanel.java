package lms.screen.common;

import java.awt.Dimension;
import java.sql.SQLException;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import lms.object.Book;
import lms.person.Person;
import lms.screen.util.Async;
import lms.screen.util.StatRow;
import lms.screen.util.StatRow.Stat;
import lms.screen.util.StatusListener;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;

/**
 * Panel tra cứu kho sách dùng chung cho mọi vai trò: tìm theo tên / tác giả / chủ đề và xem chi tiết.
 * <p>
 * Các vai trò mở rộng bằng kế thừa: thêm nút nghiệp vụ qua {@link #addAction} / {@link #setActions}
 * (đặt giữ, thêm/sửa/xóa sách) và thêm khối thống kê qua {@link #setTopExtras}.
 * Nguồn dữ liệu được tiêm vào dưới dạng {@link BookSearch} nên panel không biết đang chạy thật hay demo.
 */
public class BookCatalogPanel extends TablePanel<Book> {
	private static final long serialVersionUID = 1L;

	/** Cách tìm sách theo chế độ ALL / TITLE / AUTHOR / SUBJECT. */
	@FunctionalInterface
	public interface BookSearch {
		List<Book> find(String mode, String keyword) throws SQLException;
	}

	/** Nguồn tìm sách thật: dùng các hàm tra cứu mà mọi {@link Person} đều có. */
	public static BookSearch searchOf(Person person) {
		return (mode, keyword) -> switch (mode) {
			case "TITLE" -> person.searchByTitle(keyword);
			case "AUTHOR" -> person.searchByAuthor(keyword);
			case "SUBJECT" -> person.searchBySubject(keyword);
			default -> person.getAllBooks();
		};
	}

	private final transient BookSearch source;
	private final boolean managementMode;

	private final JTextField txtSearchBook;
	private final JComboBox<String> cboSearchType;
	private final JComboBox<String> cboStatusFilter;
	private final StatRow bookStats;
	private final JPanel pnlActions;

	/** Nút "Xem chi tiết" mặc định; lớp con có thể giữ lại hoặc thay bằng {@link #setActions}. */
	protected final JButton btnBookDetail;

	/**
	 * @param managementMode true: kiểu quản lý (có thẻ thống kê kho sách và bộ lọc trạng thái);
	 *                       false: kiểu tra cứu đơn giản
	 */
	public BookCatalogPanel(BookSearch source, StatusListener listener, boolean managementMode) {
		super(new String[] { "Mã sách", "Tên sách", "Tác giả", "Chủ đề", "Trạng thái" }, listener);
		this.source = source;
		this.managementMode = managementMode;

		// --- Thanh tìm kiếm & bộ lọc ---
		txtSearchBook = UITheme.createStyledTextField("", managementMode
				? "Nhập tên sách, tác giả hoặc chủ đề..."
				: "Nhập tên sách, tác giả hoặc chủ đề cần tìm...");
		txtSearchBook.addActionListener(e -> searchBooksAction());

		cboSearchType = managementMode
				? UITheme.createCombo(new String[] { "Tất cả", "Tên sách", "Tác giả", "Chủ đề" }, 120, 36)
				: UITheme.createCombo(new String[] { "Tất cả sách", "Theo tên sách", "Theo tác giả", "Theo chủ đề" },
						150, 36);

		JButton btnSearch = UITheme.createPrimaryButton("Tìm kiếm");
		btnSearch.setPreferredSize(new Dimension(managementMode ? 100 : 105, 36));
		btnSearch.addActionListener(e -> searchBooksAction());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(managementMode ? 90 : 95, 36));
		btnRefresh.addActionListener(e -> refreshBooks());

		JPanel pnlSearchCard;
		if (managementMode) {
			cboStatusFilter = UITheme.createCombo(new String[] { "Tất cả", "Có sẵn", "Đang được mượn" }, 145, 36);
			cboStatusFilter.addActionListener(e -> refreshTable());
			pnlSearchCard = UITheme.createSearchCard(txtSearchBook, cboSearchType, cboStatusFilter, btnSearch,
					btnRefresh);
		} else {
			cboStatusFilter = null;
			pnlSearchCard = UITheme.createSearchCard(txtSearchBook, cboSearchType, btnSearch, btnRefresh);
		}

		// --- Bảng sách ---
		table.getColumnModel().getColumn(0).setPreferredWidth(80);
		table.getColumnModel().getColumn(0).setMaxWidth(95);
		table.getColumnModel().getColumn(1).setPreferredWidth(260);
		table.getColumnModel().getColumn(4).setPreferredWidth(135);
		table.getColumnModel().getColumn(4).setCellRenderer(new UITheme.StatusBadgeRenderer());

		// --- Nút chức năng ---
		btnBookDetail = UITheme.createSecondaryButton("Xem chi tiết");
		btnBookDetail.setPreferredSize(new Dimension(120, 36));
		btnBookDetail.addActionListener(e -> showBookDetailAction());
		pnlActions = UITheme.createActionBar(btnBookDetail);

		layoutAsSearchPage(pnlSearchCard, null, pnlActions);

		if (managementMode) {
			bookStats = new StatRow(
					new Stat("Tổng số đầu sách", UITheme.PRIMARY_COLOR),
					new Stat("Sách có sẵn", UITheme.SUCCESS_COLOR),
					new Stat("Sách đang được mượn", UITheme.WARNING_COLOR));
			setTopExtras(bookStats);
		} else {
			bookStats = null;
		}
	}

	// =========================================================================
	// ĐIỂM MỞ RỘNG CHO LỚP CON
	// =========================================================================

	/** Thêm một nút nghiệp vụ vào cuối thanh nút dưới bảng. */
	protected final void addAction(JComponent button) {
		pnlActions.add(button);
		pnlActions.revalidate();
	}

	/** Thay toàn bộ thanh nút dưới bảng (bỏ nút "Xem chi tiết" mặc định). */
	protected final void setActions(JComponent... buttons) {
		pnlActions.removeAll();
		for (JComponent b : buttons) {
			pnlActions.add(b);
		}
		pnlActions.revalidate();
		pnlActions.repaint();
	}

	/** Sách đang được chọn trong bảng, hoặc null (đã cảnh báo) nếu chưa chọn. */
	protected final Book requireSelectedBook(String warning) {
		return requireSelection(warning);
	}

	// =========================================================================
	// TẢI DỮ LIỆU
	// =========================================================================

	public void refreshBooks() {
		txtSearchBook.setText("");
		cboSearchType.setSelectedIndex(0);
		if (cboStatusFilter != null) {
			cboStatusFilter.setSelectedIndex(0);
		}
		loadBooksAsync("ALL", "");
	}

	public void loadBooksAsync(String mode, String keyword) {
		loadItems("đầu sách", () -> source.find(mode, keyword), loaded -> {
			if (!managementMode) {
				return;
			}
			// Thẻ thống kê luôn tính trên toàn kho, kể cả khi đang tìm kiếm
			if ("ALL".equals(mode)) {
				updateBookStats(loaded);
			} else {
				Async.call(() -> source.find("ALL", ""), this::updateBookStats, ex -> {
				});
			}
		});
	}

	private void updateBookStats(List<Book> allBooks) {
		int total = allBooks.size();
		int issued = (int) allBooks.stream().filter(Book::isIssued).count();
		bookStats.setValue(0, total);
		bookStats.setValue(1, total - issued);
		bookStats.setValue(2, issued);
	}

	// =========================================================================
	// XỬ LÝ SỰ KIỆN
	// =========================================================================

	private void searchBooksAction() {
		String keyword = txtSearchBook.getText().trim();
		int typeIdx = cboSearchType.getSelectedIndex();

		if (typeIdx == 0 && keyword.isEmpty()) {
			loadBooksAsync("ALL", "");
			return;
		}
		if (keyword.isEmpty()) {
			UITheme.showWarning(this, "Vui lòng nhập từ khóa tìm kiếm!");
			txtSearchBook.requestFocusInWindow();
			return;
		}

		String mode = switch (typeIdx) {
			case 2 -> "AUTHOR";
			case 3 -> "SUBJECT";
			default -> "TITLE";
		};
		loadBooksAsync(mode, keyword);
	}

	private void showBookDetailAction() {
		Book b = requireSelection("Vui lòng chọn một cuốn sách để xem chi tiết!");
		if (b == null) {
			return;
		}
		String status = b.isIssued() ? "Đang được mượn" : "Có sẵn tại thư viện";
		String info = String.format(
				"Mã sách: #%d%nTên sách: %s%nTác giả: %s%nChủ đề: %s%nTrạng thái: %s",
				b.getBookId(), b.getTitle(), b.getAuthor(), b.getSubject(), status);
		JOptionPane.showMessageDialog(this, info, "Chi tiết đầu sách", JOptionPane.INFORMATION_MESSAGE);
	}

	// =========================================================================
	// HIỂN THỊ BẢNG (Template Method của TablePanel)
	// =========================================================================

	@Override
	protected Object[] toRow(Book b) {
		return new Object[] {
				b.getBookId(),
				b.getTitle(),
				b.getAuthor(),
				b.getSubject(),
				b.isIssued() ? "Đang được mượn" : "Có sẵn"
		};
	}

	@Override
	protected boolean accepts(Book b) {
		int statusIdx = cboStatusFilter != null ? cboStatusFilter.getSelectedIndex() : 0;
		return switch (statusIdx) {
			case 1 -> !b.isIssued();
			case 2 -> b.isIssued();
			default -> true;
		};
	}
}
