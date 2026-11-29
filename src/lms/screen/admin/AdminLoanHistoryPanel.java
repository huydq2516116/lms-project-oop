package lms.screen.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.formdev.flatlaf.FlatClientProperties;

import lms.database.DatabaseOperations;
import lms.object.Loan;
import lms.screen.util.UITheme;

/**
 * Panel xem lịch sử mượn/trả sách toàn hệ thống (View Issued Books History) cho Administrator.
 */
public final class AdminLoanHistoryPanel extends JPanel {
	private static final long serialVersionUID = 1L;

	private final boolean demoMode;
	private final transient AdminMockData mockData;
	private final transient AdminViewListener listener;

	private transient List<Loan> currentLoans = new ArrayList<>();
	private transient List<Loan> displayedLoans = new ArrayList<>();

	private JTextField txtSearchLoan;
	private JComboBox<String> cboLoanFilter;
	private JTable tblLoans;
	private DefaultTableModel modelLoans;

	public AdminLoanHistoryPanel(boolean demoMode, AdminMockData mockData, AdminViewListener listener) {
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.listener = listener;

		setLayout(new BorderLayout(0, 12));
		setOpaque(false);
		initUI();
	}

	private void initUI() {
		// --- Thanh tìm kiếm & bộ lọc ---
		JPanel pnlSearchCard = UITheme.createWhiteCardPanel(new BorderLayout(10, 0));
		pnlSearchCard.setBorder(new EmptyBorder(12, 14, 12, 14));

		txtSearchLoan = UITheme.createStyledTextField("", "Tìm theo mã phiếu, mã sách, mã độc giả hoặc mã NV...");
		txtSearchLoan.setPreferredSize(new Dimension(0, 36));
		txtSearchLoan.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					renderLoansTable();
				}
			}
		});

		cboLoanFilter = new JComboBox<>(new String[] {
				"Tất cả", "Đang mượn", "Đã trả", "Quá hạn chưa trả", "Chưa thanh toán phạt"
		});
		cboLoanFilter.setFont(UITheme.FONT_REGULAR);
		cboLoanFilter.setPreferredSize(new Dimension(180, 36));
		cboLoanFilter.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
		cboLoanFilter.addActionListener(e -> renderLoansTable());

		JButton btnSearch = UITheme.createPrimaryButton("Lọc");
		btnSearch.setPreferredSize(new Dimension(80, 36));
		btnSearch.addActionListener(e -> renderLoansTable());

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(95, 36));
		btnRefresh.addActionListener(e -> {
			txtSearchLoan.setText("");
			cboLoanFilter.setSelectedIndex(0);
			loadLoansAsync();
		});

		JPanel pnlSearchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		pnlSearchControls.setOpaque(false);
		pnlSearchControls.add(cboLoanFilter);
		pnlSearchControls.add(btnSearch);
		pnlSearchControls.add(btnRefresh);

		pnlSearchCard.add(txtSearchLoan, BorderLayout.CENTER);
		pnlSearchCard.add(pnlSearchControls, BorderLayout.EAST);

		add(pnlSearchCard, BorderLayout.NORTH);

		// --- Bảng lịch sử phiếu mượn ---
		String[] columns = {
				"Mã phiếu", "Mã sách", "Mã ĐG", "NV cấp", "Ngày mượn", "Hạn trả", "Ngày trả", "Trạng thái", "Tiền phạt"
		};
		modelLoans = UITheme.createReadOnlyTableModel(columns);
		tblLoans = UITheme.createStyledTable(modelLoans);
		tblLoans.getColumnModel().getColumn(0).setMaxWidth(75);
		tblLoans.getColumnModel().getColumn(1).setMaxWidth(75);
		tblLoans.getColumnModel().getColumn(2).setMaxWidth(75);
		tblLoans.getColumnModel().getColumn(3).setMaxWidth(75);
		tblLoans.getColumnModel().getColumn(7).setPreferredWidth(115);
		tblLoans.getColumnModel().getColumn(7).setCellRenderer(new UITheme.StatusBadgeRenderer());
		tblLoans.getColumnModel().getColumn(8).setPreferredWidth(130);
		tblLoans.getColumnModel().getColumn(8).setCellRenderer(new UITheme.StatusBadgeRenderer());

		JPanel pnlTableCard = UITheme.createWhiteCardPanel(new BorderLayout(0, 10));
		pnlTableCard.setBorder(new EmptyBorder(12, 14, 12, 14));
		pnlTableCard.add(new JScrollPane(tblLoans), BorderLayout.CENTER);

		// --- Nút xem chi tiết ---
		JPanel pnlActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		pnlActions.setOpaque(false);

		JButton btnViewDetail = UITheme.createSecondaryButton("Xem chi tiết phiếu");
		btnViewDetail.setPreferredSize(new Dimension(155, 36));
		btnViewDetail.addActionListener(e -> showLoanDetailAction());

		pnlActions.add(btnViewDetail);
		pnlTableCard.add(pnlActions, BorderLayout.SOUTH);

		add(pnlTableCard, BorderLayout.CENTER);
	}

	// =========================================================================
	// TẢI DỮ LIỆU
	// =========================================================================

	public void loadLoansAsync() {
		listener.onStatusUpdate("Đang tải lịch sử mượn/trả...", UITheme.PRIMARY_COLOR);
		new Thread(() -> {
			try {
				List<Loan> result = demoMode
						? mockData.getAllMockLoans()
						: DatabaseOperations.getAllLoans();
				SwingUtilities.invokeLater(() -> {
					currentLoans = result != null ? result : new ArrayList<>();
					renderLoansTable();
					listener.onStatusUpdate("Đã tải " + displayedLoans.size() + " phiếu mượn.", UITheme.TEXT_MUTED);
				});
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> {
					listener.onStatusUpdate("Lỗi tải lịch sử mượn/trả: " + ex.getMessage(), UITheme.DANGER_COLOR);
					UITheme.showError(this, "Không thể tải lịch sử mượn/trả:\n" + ex.getMessage());
				});
			}
		}).start();
	}

	// =========================================================================
	// XEM CHI TIẾT & LỌC BẢNG
	// =========================================================================

	private void showLoanDetailAction() {
		int selectedRow = tblLoans.getSelectedRow();
		if (selectedRow < 0 || selectedRow >= displayedLoans.size()) {
			UITheme.showWarning(this, "Vui lòng chọn một phiếu mượn để xem chi tiết!");
			return;
		}

		Loan l = displayedLoans.get(selectedRow);
		SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
		String issued = l.getIssuedDate() != null ? sdf.format(l.getIssuedDate()) : "-";
		String due = l.getDueDate() != null ? sdf.format(l.getDueDate()) : "-";
		String returned = l.getDateReturned() != null ? sdf.format(l.getDateReturned()) : "Chưa trả";
		String receiver = l.getReceiverId() > 0 ? "#" + l.getReceiverId() : "Chưa có";

		String detail = String.format(
				"Mã phiếu: #%d%nMã sách: #%d%nMã độc giả: #%d%nNhân viên cấp: #%d%nNhân viên nhận trả: %s%n"
						+ "Ngày mượn: %s%nHạn trả: %s%nNgày trả: %s%nTrạng thái phạt: %s",
				l.getLoanId(), l.getBookId(), l.getBorrowerId(), l.getIssuerId(), receiver,
				issued, due, returned, l.isFinePaid() ? "Đã thanh toán" : "Chưa thanh toán");
		JOptionPane.showMessageDialog(this, detail, "Chi tiết phiếu mượn", JOptionPane.INFORMATION_MESSAGE);
	}

	private void renderLoansTable() {
		modelLoans.setRowCount(0);
		displayedLoans = new ArrayList<>();

		int filterIdx = cboLoanFilter != null ? cboLoanFilter.getSelectedIndex() : 0;
		String keyword = txtSearchLoan != null ? txtSearchLoan.getText().trim().toLowerCase() : "";
		Date now = new Date();
		SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");

		for (Loan l : currentLoans) {
			boolean returned = l.getDateReturned() != null;
			boolean overdue = !returned && l.getDueDate() != null && l.getDueDate().before(now);

			if (filterIdx == 1 && returned) {
				continue;
			}
			if (filterIdx == 2 && !returned) {
				continue;
			}
			if (filterIdx == 3 && !overdue) {
				continue;
			}
			if (filterIdx == 4 && l.isFinePaid()) {
				continue;
			}

			if (!keyword.isEmpty()) {
				boolean match = String.valueOf(l.getLoanId()).contains(keyword)
						|| String.valueOf(l.getBookId()).contains(keyword)
						|| String.valueOf(l.getBorrowerId()).contains(keyword)
						|| String.valueOf(l.getIssuerId()).contains(keyword);
				if (!match) {
					continue;
				}
			}

			displayedLoans.add(l);
			String issuedStr = l.getIssuedDate() != null ? sdf.format(l.getIssuedDate()) : "-";
			String dueStr = l.getDueDate() != null ? sdf.format(l.getDueDate()) : "-";
			String returnedStr = returned ? sdf.format(l.getDateReturned()) : "Chưa trả";
			String statusStr = returned ? "Đã trả" : "Đang mượn";
			String fineStr = l.isFinePaid() ? "Đã thanh toán" : "Chưa thanh toán";

			modelLoans.addRow(new Object[] {
					l.getLoanId(),
					l.getBookId(),
					l.getBorrowerId(),
					l.getIssuerId(),
					issuedStr,
					dueStr,
					returnedStr,
					statusStr,
					fineStr
			});
		}
	}
}
