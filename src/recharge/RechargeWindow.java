package recharge;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
public class RechargeWindow extends JFrame {
    private JTextField phoneField, nameField, amountField, balanceField, pointsField;
    private JComboBox<String> activityCombo;
    private JRadioButton cashRadio, mobileRadio;
    private JCheckBox giftCheck, couponCheck, drinkCheck;
    private RechargeHandler handler;
    public RechargeWindow() {
        super("会员充值");
        setSize(500, 450);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        handler = new RechargeHandler();
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("手机号："), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        phoneField = new JTextField(15);
        panel.add(phoneField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        panel.add(new JLabel("客户名称："), gbc);
        gbc.gridx = 1;
        nameField = new JTextField(15);
        panel.add(nameField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        panel.add(new JLabel("余额："), gbc);
        gbc.gridx = 1;
        balanceField = new JTextField(15);
        balanceField.setEditable(false);
        panel.add(balanceField, gbc);
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel("积分："), gbc);
        gbc.gridx = 1;
        pointsField = new JTextField(15);
        pointsField.setEditable(false);
        panel.add(pointsField, gbc);
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("充值金额："), gbc);
        gbc.gridx = 1;
        amountField = new JTextField(15);
        panel.add(amountField, gbc);
        gbc.gridx = 0; gbc.gridy = 5;
        panel.add(new JLabel("优惠活动："), gbc);
        gbc.gridx = 1;
        activityCombo = new JComboBox<>(new String[]{"请选择优惠活动", "充100送20", "充200送50", "充300送100"});
        panel.add(activityCombo, gbc);
        gbc.gridx = 0; gbc.gridy = 6;
        panel.add(new JLabel("支付方式："), gbc);
        gbc.gridx = 1;
        JPanel payPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        cashRadio = new JRadioButton("现金", true);
        mobileRadio = new JRadioButton("移动支付");
        ButtonGroup payGroup = new ButtonGroup();
        payGroup.add(cashRadio);
        payGroup.add(mobileRadio);
        payPanel.add(cashRadio);
        payPanel.add(mobileRadio);
        panel.add(payPanel, gbc);
        gbc.gridx = 0; gbc.gridy = 7;
        panel.add(new JLabel("充值回馈："), gbc);
        gbc.gridx = 1;
        JPanel rewardPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        giftCheck = new JCheckBox("小礼品");
        couponCheck = new JCheckBox("礼券");
        drinkCheck = new JCheckBox("饮料");
        rewardPanel.add(giftCheck);
        rewardPanel.add(couponCheck);
        rewardPanel.add(drinkCheck);
        panel.add(rewardPanel, gbc);
        gbc.gridx = 0; gbc.gridy = 8; gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 10));
        JButton rechargeBtn = new JButton("充值");
        JButton resetBtn = new JButton("重置");
        JButton deleteBtn = new JButton("删除会员");
        JButton queryAllBtn = new JButton("查询所有会员");
        btnPanel.add(rechargeBtn);
        btnPanel.add(resetBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(queryAllBtn);
        panel.add(btnPanel, gbc);
        add(panel);
        phoneField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String phone = phoneField.getText().trim();
                if (phone.isEmpty()) {
                    JOptionPane.showMessageDialog(RechargeWindow.this, "手机号不能为空", "提示", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (!phone.matches("^1[3-9]\\d{9}$")) {
                    JOptionPane.showMessageDialog(RechargeWindow.this, "手机号格式不正确", "提示", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                Member member = RechargeDAO.queryMember(phone);
                if (member != null) {
                    nameField.setText(member.getName() != null ? member.getName() : "");
                    balanceField.setText(String.valueOf(member.getBalance()));
                    pointsField.setText(String.valueOf(member.getPoints()));
                } else {
                    nameField.setText("");
                    balanceField.setText("0");
                    pointsField.setText("0");
                    JOptionPane.showMessageDialog(RechargeWindow.this, "该手机号未注册，将自动注册为新会员", "提示", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        });
        amountField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String amountText = amountField.getText().trim();
                if (amountText.isEmpty()) {
                    JOptionPane.showMessageDialog(RechargeWindow.this, "充值金额不能为空", "提示", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                try {
                    double amount = Double.parseDouble(amountText);
                    if (amount <= 0) {
                        JOptionPane.showMessageDialog(RechargeWindow.this, "充值金额必须大于0", "提示", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(RechargeWindow.this, "充值金额格式不正确", "提示", JOptionPane.WARNING_MESSAGE);
                }
            }
        });
        rechargeBtn.addActionListener(e -> doRecharge());
        resetBtn.addActionListener(e -> doReset());
        deleteBtn.addActionListener(e -> doDeleteMember());
        queryAllBtn.addActionListener(e -> doQueryAllMembers());
    }
    private void doRecharge() {
        String phone = phoneField.getText().trim();
        if (!handler.validatePhone(phone)) return;
        String name = nameField.getText().trim();
        String amountText = amountField.getText().trim();
        String activity = (String) activityCombo.getSelectedItem();
        if (!handler.validateAmount(amountText, activity)) return;
        double amount = Double.parseDouble(amountText);
        String paymentMethod = cashRadio.isSelected() ? "现金" : "移动支付";
        StringBuilder rewards = new StringBuilder();
        if (giftCheck.isSelected()) rewards.append("小礼品 ");
        if (couponCheck.isSelected()) rewards.append("礼券 ");
        if (drinkCheck.isSelected()) rewards.append("饮料");
        handler.recharge(phone, name, amount, activity, paymentMethod, rewards.toString().trim());
        Member updated = RechargeDAO.queryMember(phone);
        balanceField.setText(String.valueOf(updated.getBalance()));
        pointsField.setText(String.valueOf(updated.getPoints()));
    }
    private void doReset() {
        phoneField.setText("");
        nameField.setText("");
        amountField.setText("");
        balanceField.setText("");
        pointsField.setText("");
        activityCombo.setSelectedIndex(0);
        cashRadio.setSelected(true);
        giftCheck.setSelected(false);
        couponCheck.setSelected(false);
        drinkCheck.setSelected(false);
    }
    private void doDeleteMember() {
        String phone = phoneField.getText().trim();
        if (!handler.validatePhone(phone)) return;
        Member member = RechargeDAO.queryMember(phone);
        if (member == null) {
            JOptionPane.showMessageDialog(this, "该手机号不存在，无法删除", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = member.getName() != null && !member.getName().isEmpty() ? member.getName() : phone;
        int confirm = JOptionPane.showConfirmDialog(this,
                "确定要删除会员【" + name + "】（" + phone + "）吗？\n删除后该会员的所有充值记录也将被清除，此操作不可恢复！",
                "确认删除", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            RechargeDAO.deleteMember(phone);
            JOptionPane.showMessageDialog(this, "会员【" + name + "】已删除", "提示", JOptionPane.INFORMATION_MESSAGE);
            doReset();
        }
    }
    private void doQueryAllMembers() {
        java.util.List<Member> members = RechargeDAO.queryAllMembers();
        if (members.isEmpty()) {
            JOptionPane.showMessageDialog(this, "暂无会员数据", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder("会员列表：\n\n");
        sb.append(String.format("%-15s %-10s %-10s %-10s\n", "手机号", "客户名称", "余额", "积分"));
        sb.append("----------------------------------------------\n");
        for (Member m : members) {
            sb.append(String.format("%-15s %-10s %-10.2f %-10d\n", m.getPhone(), m.getName() != null ? m.getName() : "", m.getBalance(), m.getPoints()));
        }
        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(400, 300));
        JOptionPane.showMessageDialog(this, scrollPane, "所有会员信息", JOptionPane.INFORMATION_MESSAGE);
    }
}
