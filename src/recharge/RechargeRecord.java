package recharge;
import java.time.LocalDateTime;
public class RechargeRecord {
    private int id;
    private String phone;
    private double amount;
    private String rechargeType;
    private LocalDateTime rechargeTime;
    private String paymentMethod;
    private String rewards;
    public RechargeRecord(String phone, double amount, String rechargeType, String paymentMethod, String rewards) {
        this.phone = phone;
        this.amount = amount;
        this.rechargeType = rechargeType;
        this.rechargeTime = LocalDateTime.now();
        this.paymentMethod = paymentMethod;
        this.rewards = rewards;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getRechargeType() { return rechargeType; }
    public void setRechargeType(String rechargeType) { this.rechargeType = rechargeType; }
    public LocalDateTime getRechargeTime() { return rechargeTime; }
    public void setRechargeTime(LocalDateTime rechargeTime) { this.rechargeTime = rechargeTime; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getRewards() { return rewards; }
    public void setRewards(String rewards) { this.rewards = rewards; }
}
