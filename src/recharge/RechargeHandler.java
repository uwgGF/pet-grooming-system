package recharge;
import javax.swing.*;
public class RechargeHandler {
    public boolean validatePhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "手机号不能为空", "提示", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            JOptionPane.showMessageDialog(null, "手机号格式不正确", "提示", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }
    public boolean validateAmount(String amountText, String activity) {
        if (amountText == null || amountText.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "充值金额不能为空", "提示", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null, "充值金额格式不正确", "提示", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (amount <= 0) {
            JOptionPane.showMessageDialog(null, "充值金额必须大于0", "提示", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (activity != null && !activity.equals("请选择优惠活动")) {
            double minAmount = getActivityMinAmount(activity);
            if (amount < minAmount) {
                JOptionPane.showMessageDialog(null, "充值金额需要大于或等于" + minAmount, "提示", JOptionPane.WARNING_MESSAGE);
                return false;
            }
        }
        return true;
    }
    private double getActivityMinAmount(String activity) {
        if (activity.contains("充100送20")) return 100;
        if (activity.contains("充200送50")) return 200;
        if (activity.contains("充300送100")) return 300;
        return 0;
    }
    public void recharge(String phone, String name, double amount, String activity, String paymentMethod, String rewards) {
        // 如果输入了姓名，先更新该手机号最新记录中的姓名
        if (name != null && !name.trim().isEmpty()) {
            RechargeDAO.updateLatestName(phone, name);
        }
        String rechargeType = activity != null && !activity.equals("请选择优惠活动") ? activity : "普通充值";
        RechargeRecord record = new RechargeRecord(phone, amount, rechargeType, paymentMethod, rewards);
        RechargeDAO.addRechargeRecord(record);
        Member updated = RechargeDAO.queryMember(phone);
        JOptionPane.showMessageDialog(null,
                "充值成功！\n当前余额：" + updated.getBalance() + " 元\n当前积分：" + updated.getPoints(),
                "提示", JOptionPane.INFORMATION_MESSAGE);
    }
}
