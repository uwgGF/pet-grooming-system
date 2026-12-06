package recharge;
import javax.swing.*;
public class RechargeMain {
    public static void main(String[] args) {
        RechargeDAO.initDB();
        SwingUtilities.invokeLater(() -> {
            RechargeWindow window = new RechargeWindow();
            window.setVisible(true);
        });
    }
}
