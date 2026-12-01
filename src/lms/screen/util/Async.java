package lms.screen.util;

import java.sql.SQLException;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

/**
 * Chạy tác vụ chậm (truy vấn DB) trên luồng nền và trả kết quả về luồng giao diện (EDT).
 */
public final class Async {

	/** Tác vụ có trả kết quả. */
	@FunctionalInterface
	public interface Work<T> {
		T run() throws SQLException;
	}

	/** Tác vụ không trả kết quả. */
	@FunctionalInterface
	public interface Task {
		void run() throws SQLException;
	}

	private Async() {
	}

	/**
	 * Chạy {@code work} ở luồng nền; thành công thì gọi {@code onSuccess(kết quả)}, lỗi SQL thì gọi
	 * {@code onError} — cả hai đều chạy trên EDT.
	 */
	public static <T> void call(Work<T> work, Consumer<T> onSuccess, Consumer<SQLException> onError) {
		new Thread(() -> {
			try {
				T result = work.run();
				SwingUtilities.invokeLater(() -> onSuccess.accept(result));
			} catch (SQLException ex) {
				SwingUtilities.invokeLater(() -> onError.accept(ex));
			}
		}).start();
	}

	/** Giống {@link #call} nhưng cho tác vụ không có kết quả. */
	public static void run(Task task, Runnable onSuccess, Consumer<SQLException> onError) {
		call(() -> {
			task.run();
			return null;
		}, ignored -> onSuccess.run(), onError);
	}
}
