package lms.screen.util;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Gắn danh sách gợi ý (autocomplete) vào một ô nhập: vừa gõ vừa hiện các mục phù hợp phía dưới.
 * <ul>
 * <li>↑ / ↓ chọn gợi ý, Enter chấp nhận gợi ý đang chọn (không chọn gì thì Enter hoạt động như bình thường).</li>
 * <li>Esc, rời khỏi ô hoặc di chuyển / đổi cỡ cửa sổ thì đóng; bấm chuột vào một gợi ý để chọn.</li>
 * </ul>
 * Danh sách gợi ý nằm trong một cửa sổ nhẹ <b>không nhận focus</b> nên ô nhập luôn giữ focus và người dùng gõ liên tục được
 * (dùng {@code JPopupMenu} sẽ làm menu cướp focus của ô nhập).
 */
public final class AutoSuggest {
	private static final int ROW_HEIGHT = 30;

	private final JTextField field;
	private final Function<String, List<String>> provider;
	private final Runnable onAccept;

	private final DefaultListModel<String> model = new DefaultListModel<>();
	private final JList<String> list = new JList<>(model);
	private JWindow popup;
	private boolean updating;

	private AutoSuggest(JTextField field, Function<String, List<String>> provider, Runnable onAccept) {
		this.field = field;
		this.provider = provider;
		this.onAccept = onAccept;
		buildList();
		listenToField();
	}

	/**
	 * @param provider cho từ khóa đang gõ, trả về danh sách gợi ý (rỗng nếu không có)
	 * @param onAccept việc làm khi người dùng chấp nhận một gợi ý (thường là chạy tìm kiếm)
	 */
	public static void install(JTextField field, Function<String, List<String>> provider, Runnable onAccept) {
		new AutoSuggest(field, provider, onAccept);
	}

	private void buildList() {
		list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		list.setFixedCellHeight(ROW_HEIGHT);
		list.setFocusable(false);
		list.setBackground(Color.WHITE);
		list.setCellRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean selected,
					boolean focus) {
				super.getListCellRendererComponent(l, value, index, selected, false);
				setFont(UITheme.FONT_REGULAR);
				setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
				return this;
			}
		});
		list.addMouseMotionListener(new MouseAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				list.setSelectedIndex(list.locationToIndex(e.getPoint()));
			}
		});
		list.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int index = list.locationToIndex(e.getPoint());
				if (index >= 0) {
					list.setSelectedIndex(index);
					accept();
				}
			}
		});
	}

	private void listenToField() {
		field.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				scheduleRefresh();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				scheduleRefresh();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				scheduleRefresh();
			}
		});
		field.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (!isPopupVisible()) {
					return;
				}
				switch (e.getKeyCode()) {
					case KeyEvent.VK_DOWN -> {
						moveSelection(1);
						e.consume();
					}
					case KeyEvent.VK_UP -> {
						moveSelection(-1);
						e.consume();
					}
					case KeyEvent.VK_ESCAPE -> {
						hidePopup();
						e.consume();
					}
					case KeyEvent.VK_ENTER -> {
						if (list.getSelectedIndex() >= 0) {
							accept();
							e.consume();
						}
					}
					default -> {
					}
				}
			}
		});
		field.addFocusListener(new FocusAdapter() {
			@Override
			public void focusLost(FocusEvent e) {
				hidePopup();
			}
		});
		// Ô nhập bị ẩn đi (ví dụ chuyển sang tab khác) thì đóng gợi ý
		field.addHierarchyListener(e -> {
			if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !field.isShowing()) {
				hidePopup();
			}
		});
	}

	/** Cập nhật sau khi Document xử lý xong (không đổi giao diện ngay trong lúc đang thông báo thay đổi). */
	private void scheduleRefresh() {
		if (!updating) {
			SwingUtilities.invokeLater(this::refresh);
		}
	}

	private void refresh() {
		List<String> suggestions = provider.apply(field.getText());
		if (suggestions.isEmpty() || !field.isShowing()) {
			hidePopup();
			return;
		}
		model.clear();
		suggestions.forEach(model::addElement);
		list.clearSelection();

		int width = Math.max(field.getWidth(), 200);
		int height = suggestions.size() * ROW_HEIGHT + 2;
		JWindow window = ensurePopup();
		Point origin = field.getLocationOnScreen();
		window.setSize(new Dimension(width, height));
		window.setLocation(origin.x, origin.y + field.getHeight());
		window.setVisible(true);
		list.repaint();
	}

	/** Tạo (một lần) cửa sổ nhẹ chứa danh sách, thuộc cùng cửa sổ chính với ô nhập. */
	private JWindow ensurePopup() {
		if (popup == null) {
			Window owner = SwingUtilities.getWindowAncestor(field);
			popup = new JWindow(owner);
			popup.setFocusableWindowState(false);
			popup.getContentPane().add(list);
			((JComponent) popup.getContentPane())
					.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_COLOR));
			if (owner != null) {
				// Cửa sổ chính di chuyển / đổi cỡ thì gợi ý không còn đúng vị trí nên đóng lại
				owner.addComponentListener(new ComponentAdapter() {
					@Override
					public void componentMoved(ComponentEvent e) {
						hidePopup();
					}

					@Override
					public void componentResized(ComponentEvent e) {
						hidePopup();
					}

					@Override
					public void componentHidden(ComponentEvent e) {
						hidePopup();
					}
				});
			}
		}
		return popup;
	}

	private boolean isPopupVisible() {
		return popup != null && popup.isVisible();
	}

	private void hidePopup() {
		if (popup != null) {
			popup.setVisible(false);
		}
	}

	private void moveSelection(int step) {
		int count = model.getSize();
		int next = list.getSelectedIndex() + step;
		list.setSelectedIndex(next < 0 ? count - 1 : next % count);
	}

	private void accept() {
		String value = list.getSelectedValue();
		if (value == null) {
			return;
		}
		updating = true;
		field.setText(value);
		updating = false;
		hidePopup();
		onAccept.run();
	}
}
