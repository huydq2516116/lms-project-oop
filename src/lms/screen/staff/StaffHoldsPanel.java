package lms.screen.staff;

import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JOptionPane;

import lms.object.HoldRequest;
import lms.person.Staff;
import lms.screen.util.ServiceCall;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;

/**
 * Panel xử lý yêu cầu đặt giữ sách: cho mượn theo đặt giữ hoặc hủy yêu cầu.
 * Dùng chung cho Clerk và Librarian vì nghiệp vụ nằm ở lớp cha {@link Staff}.
 */
public final class StaffHoldsPanel extends TablePanel<HoldRequest> {
	private static final long serialVersionUID = 1L;

	private final transient Staff staff;
	private final boolean demoMode;
	private final transient StaffMockData mockData;
	private final transient StaffViewListener viewListener;

	private final JButton btnFulfillHold = UITheme.createPrimaryButton("Cho mượn theo đặt giữ");
	private final JButton btnCancelHold = UITheme.createDangerButton("Hủy yêu cầu đặt giữ");

	public StaffHoldsPanel(Staff staff, boolean demoMode, StaffMockData mockData, StaffViewListener listener) {
		super(new String[] { "Mã yêu cầu", "Mã sách", "Mã ĐG", "Ngày yêu cầu" }, listener);
		this.staff = staff;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		table.getColumnModel().getColumn(0).setMaxWidth(100);
		table.getColumnModel().getColumn(1).setMaxWidth(85);
		table.getColumnModel().getColumn(2).setMaxWidth(85);

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(100, 34));
		btnRefresh.addActionListener(e -> loadHoldRequestsAsync());

		btnCancelHold.setPreferredSize(new Dimension(170, 36));
		btnCancelHold.addActionListener(e -> cancelHoldAction());
		btnFulfillHold.setPreferredSize(new Dimension(195, 36));
		btnFulfillHold.addActionListener(e -> fulfillHoldAction());

		layoutAsCard("Danh sách yêu cầu đặt giữ sách đang chờ xử lý", btnRefresh,
				UITheme.createActionBar(btnCancelHold, btnFulfillHold));
	}

	public void loadHoldRequestsAsync() {
		// Lỗi tải chỉ báo trên thanh trạng thái, không mở hộp thoại (giống hành vi cũ)
		loadItems("yêu cầu đặt giữ",
				() -> demoMode ? mockData.getAllMockHoldRequests() : staff.getAllHoldRequests(),
				holds -> viewListener.onPendingHoldsCountChanged(holds.size()), false);
	}

	private void fulfillHoldAction() {
		HoldRequest req = requireSelection("Vui lòng chọn một yêu cầu đặt giữ để cho mượn!");
		if (req == null) {
			return;
		}
		if (!UITheme.confirm(this,
				"Xác nhận cho mượn sách #" + req.getBookId() + " cho Độc giả #" + req.getBorrowerId()
						+ "?\n(Yêu cầu đặt giữ #" + req.getHoldRequestId() + " sẽ bị xóa)",
				"Cho mượn theo đặt giữ", JOptionPane.QUESTION_MESSAGE)) {
			return;
		}

		int index = getItems().indexOf(req);
		ServiceCall.on(this, listener)
				.disabling(btnFulfillHold).busy("Đang xử lý cho mượn theo đặt giữ...")
				.success("Cho mượn theo đặt giữ thành công!")
				.successDialog("Đã lập phiếu mượn sách #" + req.getBookId()
						+ " cho Độc giả #" + req.getBorrowerId() + ".")
				.then(viewListener::onDataChanged)
				.failure("Lỗi xử lý", "Không thể xử lý cho mượn")
				.run(() -> {
					if (demoMode) {
						mockData.addMockLoan(req.getBookId(), req.getBorrowerId());
						mockData.removeMockHoldRequest(index);
					} else {
						// Lập phiếu mượn và xóa yêu cầu đặt giữ trong cùng một transaction
						staff.fulfillHold(req);
					}
				});
	}

	private void cancelHoldAction() {
		HoldRequest req = requireSelection("Vui lòng chọn một yêu cầu đặt giữ cần hủy!");
		if (req == null) {
			return;
		}
		if (!UITheme.confirm(this, "Bạn chắc chắn muốn hủy yêu cầu đặt giữ #" + req.getHoldRequestId() + "?",
				"Xác nhận hủy đặt giữ", JOptionPane.WARNING_MESSAGE)) {
			return;
		}

		int index = getItems().indexOf(req);
		ServiceCall.on(this, listener)
				.disabling(btnCancelHold)
				.success("Đã hủy yêu cầu đặt giữ.")
				.then(this::loadHoldRequestsAsync)
				.failure("Lỗi hủy đặt giữ", "Không thể hủy yêu cầu đặt giữ")
				.run(() -> {
					if (demoMode) {
						mockData.removeMockHoldRequest(index);
					} else {
						staff.cancelHoldRequest(req.getHoldRequestId());
					}
				});
	}

	@Override
	protected Object[] toRow(HoldRequest hr) {
		return new Object[] {
				hr.getHoldRequestId(),
				hr.getBookId(),
				hr.getBorrowerId(),
				UITheme.formatDate(hr.getRequestDate())
		};
	}
}
