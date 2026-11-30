package lms.screen.util;

import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * Ảnh dùng chung của ứng dụng (biểu tượng cửa sổ / taskbar), nạp từ thư mục tài nguyên
 * {@code src/main/resources/images}. Nếu không tìm thấy ảnh thì mọi hàm đều bỏ qua êm, ứng dụng vẫn chạy bình thường.
 */
public final class AppImages {
	private static final String ICON_PATH = "/images/library-icon.jpg";
	private static final int[] ICON_SIZES = { 16, 24, 32, 48, 64, 128, 256 };

	private static final BufferedImage ICON = load(ICON_PATH);

	private AppImages() {
	}

	private static BufferedImage load(String path) {
		try (InputStream in = AppImages.class.getResourceAsStream(path)) {
			return in != null ? ImageIO.read(in) : null;
		} catch (IOException ex) {
			return null;
		}
	}

	/** Đặt biểu tượng (cửa sổ, taskbar) cho cửa sổ; bỏ qua nếu không có ảnh biểu tượng. */
	public static void applyWindowIcon(Window window) {
		if (ICON == null) {
			return;
		}
		List<java.awt.Image> icons = new ArrayList<>();
		for (int size : ICON_SIZES) {
			icons.add(ICON.getScaledInstance(size, size, java.awt.Image.SCALE_SMOOTH));
		}
		window.setIconImages(icons);
	}
}
