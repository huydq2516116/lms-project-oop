package lms.screen.util;

import java.awt.Component;

import javax.swing.AbstractButton;

/**
 * Mô tả một thao tác nghiệp vụ gọi xuống tầng dưới từ giao diện, theo mẫu chung:
 * khóa nút → báo "đang xử lý" → chạy nền → mở khóa nút → báo thành công / thất bại.
 *
 * <pre>
 * ServiceCall.on(this, listener)
 *         .disabling(btnSave).busy("Đang lưu...")
 *         .success("Lưu thành công!").successDialog("Đã lưu xong.")
 *         .then(listener::onDataChanged)
 *         .failure("Lỗi lưu", "Không thể lưu")
 *         .run(() -> service.save());
 * </pre>
 */
public final class ServiceCall {
	private final Component parent;
	private final StatusListener listener;

	private AbstractButton[] buttons = new AbstractButton[0];
	private String busyMessage;
	private String successStatus;
	private String successDialog;
	private Runnable afterSuccess;
	private String errorStatusPrefix = "Lỗi";
	private String errorDialogPrefix;

	private ServiceCall(Component parent, StatusListener listener) {
		this.parent = parent;
		this.listener = listener;
	}

	public static ServiceCall on(Component parent, StatusListener listener) {
		return new ServiceCall(parent, listener);
	}

	/** Các nút bị khóa trong lúc xử lý và được mở lại khi xong (kể cả khi lỗi). */
	public ServiceCall disabling(AbstractButton... buttons) {
		this.buttons = buttons;
		return this;
	}

	/** Thông báo trên thanh trạng thái trong lúc xử lý. */
	public ServiceCall busy(String message) {
		this.busyMessage = message;
		return this;
	}

	/** Thông báo trên thanh trạng thái khi thành công. */
	public ServiceCall success(String statusMessage) {
		this.successStatus = statusMessage;
		return this;
	}

	/** Hộp thoại thông tin hiển thị khi thành công (tùy chọn). */
	public ServiceCall successDialog(String message) {
		this.successDialog = message;
		return this;
	}

	/** Việc cần làm tiếp sau khi thành công (làm mới dữ liệu, ...). */
	public ServiceCall then(Runnable action) {
		this.afterSuccess = action;
		return this;
	}

	/**
	 * Xử lý khi lỗi: thanh trạng thái hiện "{statusPrefix}: {lỗi}", hộp thoại lỗi hiện
	 * "{dialogPrefix}:\n{lỗi}" (dialogPrefix = null thì không mở hộp thoại).
	 */
	public ServiceCall failure(String statusPrefix, String dialogPrefix) {
		this.errorStatusPrefix = statusPrefix;
		this.errorDialogPrefix = dialogPrefix;
		return this;
	}

	public void run(Async.Task task) {
		setButtonsEnabled(false);
		if (busyMessage != null) {
			listener.onStatusUpdate(busyMessage, UITheme.PRIMARY_COLOR);
		}
		Async.run(task, () -> {
			setButtonsEnabled(true);
			if (successStatus != null) {
				listener.onStatusUpdate(successStatus, UITheme.SUCCESS_COLOR);
			}
			if (successDialog != null) {
				UITheme.showInfo(parent, successDialog);
			}
			if (afterSuccess != null) {
				afterSuccess.run();
			}
		}, ex -> {
			setButtonsEnabled(true);
			listener.onStatusUpdate(errorStatusPrefix + ": " + ex.getMessage(), UITheme.DANGER_COLOR);
			if (errorDialogPrefix != null) {
				UITheme.showError(parent, errorDialogPrefix + ":\n" + ex.getMessage());
			}
		});
	}

	private void setButtonsEnabled(boolean enabled) {
		for (AbstractButton b : buttons) {
			b.setEnabled(enabled);
		}
	}
}
