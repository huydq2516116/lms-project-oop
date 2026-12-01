package lms;

import java.sql.SQLException;

import lms.database.DatabaseOperations;
import lms.screen.LoginScreen;

public class LMS {

	public static void main(String[] args) {
            try {
                DatabaseOperations.getConnection();
            } catch (SQLException ex) {
                System.getLogger(LMS.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
		new LoginScreen();
	}

}
