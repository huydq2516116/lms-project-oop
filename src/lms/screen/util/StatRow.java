package lms.screen.util;

import java.awt.Color;
import java.awt.GridLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Hàng các thẻ thống kê (tiêu đề nhỏ + con số lớn) đặt ngang bằng nhau.
 */
public final class StatRow extends JPanel {
	private static final long serialVersionUID = 1L;

	/** Một thẻ thống kê: tiêu đề và màu của con số. */
	public record Stat(String title, Color color) {
	}

	private final JLabel[] values;

	public StatRow(Stat... stats) {
		super(new GridLayout(1, stats.length, 14, 0));
		setOpaque(false);
		values = new JLabel[stats.length];
		for (int i = 0; i < stats.length; i++) {
			values[i] = new JLabel("0");
			add(UITheme.createStatCard(stats[i].title(), values[i], stats[i].color()));
		}
	}

	/** Đặt con số của thẻ thứ {@code index} (tính từ 0). */
	public void setValue(int index, int value) {
		values[index].setText(String.valueOf(value));
	}
}
