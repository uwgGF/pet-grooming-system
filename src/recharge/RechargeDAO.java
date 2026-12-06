package recharge;
import java.sql.*;
import java.time.format.DateTimeFormatter;
public class RechargeDAO {
    private static final String DB_URL;
    static {
        // 固定使用 src/recharge/recharge.db，确保 IDEA 和命令行运行时数据一致
        String dbPath = "src/recharge/recharge.db";
        DB_URL = "jdbc:sqlite:" + dbPath;
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            ex.printStackTrace();
        }
    }
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }
    public static void initDB() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            // 合并为一张表：每次充值一条记录，包含会员信息和充值信息
            stmt.execute("CREATE TABLE IF NOT EXISTS recharge_data (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "phone TEXT, name TEXT DEFAULT '', balance REAL DEFAULT 0, points INTEGER DEFAULT 0, " +
                    "amount REAL, recharge_type TEXT, recharge_time TEXT, payment_method TEXT, rewards TEXT)");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    public static Member queryMember(String phone) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM recharge_data WHERE phone = ? ORDER BY id DESC LIMIT 1")) {
            ps.setString(1, phone);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Member(rs.getString("phone"), rs.getString("name"), rs.getDouble("balance"), rs.getInt("points"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    public static void updateLatestName(String phone, String name) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE recharge_data SET name = ? WHERE phone = ? AND id = (SELECT MAX(id) FROM recharge_data WHERE phone = ?)")) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    // 获取当前余额和积分（取该手机号最新一条记录）
    private static double[] getCurrentBalancePoints(Connection conn, String phone) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT balance, points FROM recharge_data WHERE phone = ? ORDER BY id DESC LIMIT 1")) {
            ps.setString(1, phone);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new double[]{rs.getDouble("balance"), rs.getInt("points")};
            }
        }
        return new double[]{0, 0};
    }

    public static void addRechargeRecord(RechargeRecord record) {
        try (Connection conn = getConnection()) {
            // 先获取当前余额和积分
            double[] current = getCurrentBalancePoints(conn, record.getPhone());
            double newBalance = current[0] + record.getAmount();
            int newPoints = (int) current[1] + (int) (record.getAmount() / 10);

            // 查询当前姓名
            String name = "";
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT name FROM recharge_data WHERE phone = ? ORDER BY id DESC LIMIT 1")) {
                ps.setString(1, record.getPhone());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) name = rs.getString("name");
            }

            // 插入一条完整记录
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO recharge_data (phone, name, balance, points, amount, recharge_type, recharge_time, payment_method, rewards) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, record.getPhone());
                ps.setString(2, name);
                ps.setDouble(3, newBalance);
                ps.setInt(4, newPoints);
                ps.setDouble(5, record.getAmount());
                ps.setString(6, record.getRechargeType());
                ps.setString(7, record.getRechargeTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                ps.setString(8, record.getPaymentMethod());
                ps.setString(9, record.getRewards());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    public static void deleteMember(String phone) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM recharge_data WHERE phone = ?")) {
            ps.setString(1, phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    public static java.util.List<Member> queryAllMembers() {
        java.util.List<Member> members = new java.util.ArrayList<>();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT phone, name, balance, points FROM recharge_data " +
                     "WHERE id IN (SELECT MAX(id) FROM recharge_data GROUP BY phone) " +
                     "ORDER BY phone")) {
            while (rs.next()) {
                members.add(new Member(rs.getString("phone"), rs.getString("name"), rs.getDouble("balance"), rs.getInt("points")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return members;
    }
}
