package lms;

import javax.swing.SwingUtilities;
import java.sql.SQLException;

import lms.database.DatabaseOperations;
import lms.screen.LoginScreen;

public class LMS {

	public static void main(String[] args) {
		// Nạp cấu hình database (neon.env) trước khi dựng giao diện
		try {
			DatabaseOperations.getConnection();
		} catch (SQLException ex) {
			System.getLogger(LMS.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
		}
		// Khởi chạy giao diện trên Event Dispatch Thread theo quy tắc Swing của dự án
		SwingUtilities.invokeLater(LoginScreen::new);
	}

}
