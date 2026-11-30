package lms.screen.borrower;

import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JOptionPane;

import lms.object.HoldRequest;
import lms.person.Borrower;
import lms.screen.util.ServiceCall;
import lms.screen.util.TablePanel;
import lms.screen.util.UITheme;

/**
 * Panel quản lý danh sách yêu cầu đặt giữ sách và thao tác hủy đặt giữ.
 */
public final class HoldsPanel extends TablePanel<HoldRequest> {
	private static final long serialVersionUID = 1L;

	private final transient Borrower borrower;
	private final boolean demoMode;
	private final transient BorrowerMockData mockData;
	private final transient BorrowerViewListener viewListener;

	private final JButton btnCancelHold = UITheme.createDangerButton("Hủy yêu cầu đặt giữ");

	public HoldsPanel(Borrower borrower, boolean demoMode, BorrowerMockData mockData,
			BorrowerViewListener listener) {
		super(new String[] { "Mã yêu cầu", "Mã sách", "Ngày yêu cầu" }, listener);
		this.borrower = borrower;
		this.demoMode = demoMode;
		this.mockData = mockData;
		this.viewListener = listener;

		JButton btnRefresh = UITheme.createSecondaryButton("Làm mới");
		btnRefresh.setPreferredSize(new Dimension(100, 34));
		btnRefresh.addActionListener(e -> loadHoldRequestsAsync());

		btnCancelHold.setPreferredSize(new Dimension(175, 36));
		btnCancelHold.addActionListener(e -> cancelHoldRequestAction());

		layoutAsCard("Danh sách yêu cầu giữ sách bạn đã đăng ký", btnRefresh,
				UITheme.createActionBar(0, btnCancelHold));
	}

	public void loadHoldRequestsAsync() {
		loadItemsQuietly("yêu cầu đặt giữ",
				() -> demoMode ? mockData.createMockHoldRequests() : borrower.getHoldRequests(),
				holds -> viewListener.onHoldsCountChanged(holds.size()));
	}

	private void cancelHoldRequestAction() {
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
						borrower.cancelHold(req.getHoldRequestId());
					}
				});
	}

	@Override
	protected Object[] toRow(HoldRequest hr) {
		return new Object[] { hr.getHoldRequestId(), hr.getBookId(), UITheme.formatDate(hr.getRequestDate()) };
	}
}
