package lms;

import javax.swing.SwingUtilities;

import lms.screen.LoginScreen;

public class LMS {

	public static void main(String[] args) {
		// Khởi chạy giao diện trên Event Dispatch Thread theo quy tắc Swing của dự án
		SwingUtilities.invokeLater(LoginScreen::new);
	}

}
