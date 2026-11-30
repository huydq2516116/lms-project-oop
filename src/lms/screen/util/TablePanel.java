package lms.screen.util;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * Lớp cha cho mọi panel hiển thị một danh sách đối tượng dạng bảng.
 * <p>
 * Lớp này giữ danh sách dữ liệu, bảng, việc lọc, ánh xạ dòng ↔ đối tượng và việc tải dữ liệu nền.
 * Lớp con chỉ cần cho biết cách chuyển một đối tượng thành dòng ({@link #toRow}), tùy chọn
 * lọc ({@link #accepts}) và tự dựng các nút nghiệp vụ.
 *
 * @param <T> kiểu đối tượng của mỗi dòng
 */
public abstract class TablePanel<T> extends JPanel {
	private static final long serialVersionUID = 1L;

	protected final transient StatusListener listener;
	protected final DefaultTableModel model;
	protected final JTable table;

	private transient List<T> allItems = new ArrayList<>();
	private transient List<T> shownItems = new ArrayList<>();
	private JPanel pnlTop;

	protected TablePanel(String[] columns, StatusListener listener) {
		this.listener = listener;
		this.model = UITheme.createReadOnlyTableModel(columns);
		this.table = UITheme.createStyledTable(model);
	}

	// =========================================================================
	// DỮ LIỆU & HIỂN THỊ (Template Method)
	// =========================================================================

	/** Chuyển một đối tượng thành dòng hiển thị trong bảng. */
	protected abstract Object[] toRow(T item);

	/** Điều kiện lọc hiển thị; mặc định hiển thị tất cả. */
	protected boolean accepts(T item) {
		return true;
	}

	/** Thay toàn bộ dữ liệu và vẽ lại bảng. */
	protected final void setItems(List<T> items) {
		allItems = items != null ? items : new ArrayList<>();
		refreshTable();
	}

	/** Danh sách đầy đủ (trước khi lọc). */
	protected final List<T> getItems() {
		return allItems;
	}

	/** Danh sách đang hiển thị trong bảng (sau khi lọc), cùng thứ tự với các dòng. */
	protected final List<T> getShownItems() {
		return shownItems;
	}

	/** Vẽ lại bảng theo điều kiện lọc hiện tại. */
	protected final void refreshTable() {
		model.setRowCount(0);
		shownItems = new ArrayList<>();
		for (T item : allItems) {
			if (accepts(item)) {
				shownItems.add(item);
				model.addRow(toRow(item));
			}
		}
	}

	/**
	 * Lấy đối tượng ở dòng đang chọn; nếu chưa chọn dòng nào thì hiện cảnh báo {@code warning} và trả về null.
	 */
	protected final T requireSelection(String warning) {
		int row = table.getSelectedRow();
		if (row < 0 || row >= shownItems.size()) {
			UITheme.showWarning(this, warning);
			return null;
		}
		return shownItems.get(row);
	}

	// =========================================================================
	// TẢI DỮ LIỆU NỀN
	// =========================================================================

	/**
	 * Tải danh sách ở luồng nền rồi hiển thị; báo tiến trình / kết quả / lỗi (kèm hộp thoại lỗi) lên thanh trạng thái.
	 *
	 * @param noun      tên đối tượng dùng trong thông báo, ví dụ "phiếu mượn"
	 * @param afterLoad việc làm thêm sau khi tải xong (có thể null)
	 */
	protected final void loadItems(String noun, Async.Work<List<T>> work, Consumer<List<T>> afterLoad) {
		loadItems(noun, work, afterLoad, true);
	}

	/** Như {@link #loadItems(String, Async.Work, Consumer)}; {@code errorDialog} = false thì lỗi chỉ báo trên thanh trạng thái. */
	protected final void loadItems(String noun, Async.Work<List<T>> work, Consumer<List<T>> afterLoad,
			boolean errorDialog) {
		listener.onStatusUpdate("Đang tải " + noun + "...", UITheme.PRIMARY_COLOR);
		Async.call(work, result -> {
			applyLoaded(result, afterLoad);
			listener.onStatusUpdate("Đã tải " + shownItems.size() + " " + noun + ".", UITheme.TEXT_MUTED);
		}, ex -> {
			listener.onStatusUpdate("Lỗi tải " + noun + ": " + ex.getMessage(), UITheme.DANGER_COLOR);
			if (errorDialog) {
				UITheme.showError(this, "Không thể tải " + noun + ":\n" + ex.getMessage());
			}
		});
	}

	/** Như {@link #loadItems} nhưng im lặng: không báo tiến trình, không mở hộp thoại; chỉ báo khi lỗi. */
	protected final void loadItemsQuietly(String noun, Async.Work<List<T>> work, Consumer<List<T>> afterLoad) {
		Async.call(work, result -> applyLoaded(result, afterLoad),
				ex -> listener.onStatusUpdate("Lỗi tải " + noun + ": " + ex.getMessage(), UITheme.DANGER_COLOR));
	}

	private void applyLoaded(List<T> result, Consumer<List<T>> afterLoad) {
		setItems(result);
		if (afterLoad != null) {
			afterLoad.accept(getItems());
		}
	}

	// =========================================================================
	// BỐ CỤC CHUNG
	// =========================================================================

	/**
	 * Bố cục "trang tìm kiếm": thẻ tìm kiếm ở trên (có thể chèn thêm phần thống kê phía trên cùng
	 * bằng {@link #setTopExtras}), thẻ bảng + thanh nút ở dưới.
	 *
	 * @param note ghi chú nhỏ phía trên bảng (có thể null)
	 */
	protected final void layoutAsSearchPage(JComponent searchCard, JComponent note, JComponent actions) {
		setLayout(new BorderLayout(0, 12));
		setOpaque(false);

		pnlTop = new JPanel(new BorderLayout(0, 12));
		pnlTop.setOpaque(false);
		pnlTop.add(searchCard, BorderLayout.SOUTH);

		add(pnlTop, BorderLayout.NORTH);
		add(UITheme.createTableCard(table, note, actions), BorderLayout.CENTER);
	}

	/**
	 * Bố cục "thẻ danh sách": mô tả + nút làm mới ở đầu, bảng ở giữa, thanh nút (tùy chọn) ở cuối.
	 *
	 * @param rightHeader thành phần bên phải của phần đầu (thường là bộ lọc + nút Làm mới)
	 * @param actions     thanh nút thao tác dưới bảng (có thể null)
	 */
	protected final void layoutAsCard(String description, JComponent rightHeader, JComponent actions) {
		setLayout(new BorderLayout(0, 12));
		setBackground(UITheme.CARD_BG);
		putClientProperty(FlatClientProperties.STYLE, UITheme.STYLE_CARD);
		setBorder(new EmptyBorder(14, 16, 14, 16));

		JLabel lblDesc = new JLabel(description);
		lblDesc.setFont(UITheme.FONT_REGULAR);
		lblDesc.setForeground(UITheme.TEXT_MUTED);

		JPanel pnlHeader = new JPanel(new BorderLayout());
		pnlHeader.setOpaque(false);
		pnlHeader.add(lblDesc, BorderLayout.WEST);
		pnlHeader.add(rightHeader, BorderLayout.EAST);

		add(pnlHeader, BorderLayout.NORTH);
		add(new JScrollPane(table), BorderLayout.CENTER);
		if (actions != null) {
			add(actions, BorderLayout.SOUTH);
		}
	}

	/** Chèn thành phần (ví dụ hàng thẻ thống kê) phía trên thẻ tìm kiếm của {@link #layoutAsSearchPage}. */
	protected final void setTopExtras(JComponent extras) {
		pnlTop.add(extras, BorderLayout.NORTH);
		((BorderLayout) getLayout()).setVgap(14);
		revalidate();
	}
}
