package recharge;
public class Member {
    private String phone;
    private String name;
    private double balance;
    private int points;
    public Member(String phone, String name, double balance, int points) {
        this.phone = phone;
        this.name = name;
        this.balance = balance;
        this.points = points;
    }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
}
