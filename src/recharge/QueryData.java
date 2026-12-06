package recharge;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class QueryData {
    
    public static void main(String[] args) throws Exception {
        Class.forName("org.sqlite.JDBC");
        
        String[] dbPaths = {"src/recharge/recharge.db", "out/production/dygcx/recharge/recharge.db"};
        
        for (String dbPath : dbPaths) {
            System.out.println(">>> 数据库: " + dbPath);
            
            try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
                 Statement stmt = conn.createStatement()) {
                
                System.out.println("========== 充值数据表 ==========\n");
                
                ResultSet rs = stmt.executeQuery("SELECT * FROM recharge_data");
                
                // 读取所有数据
                java.util.List<String[]> rows = new java.util.ArrayList<>();
                while (rs.next()) {
                    // 格式化时间为 yyyy-MM-dd
                    String timeStr = rs.getString("recharge_time");
                    if (timeStr != null && timeStr.length() >= 10) {
                        timeStr = timeStr.substring(0, 10);  // 只保留年月日部分
                    }
                    
                    String[] row = {
                        String.valueOf(rs.getInt("id")),
                        rs.getString("phone"),
                        rs.getString("name") == null ? "" : rs.getString("name"),
                        String.format("%.2f", rs.getDouble("balance")),
                        String.valueOf(rs.getInt("points")),
                        String.format("%.2f", rs.getDouble("amount")),
                        rs.getString("recharge_type"),
                        timeStr,
                        rs.getString("payment_method"),
                        rs.getString("rewards") == null ? "" : rs.getString("rewards")
                    };
                    rows.add(row);
                }
                if (rows.isEmpty()) {
                    System.out.println("（暂无数据）\n");
                    continue;
                }
                // 定义列名（使用英文）和更宽的固定列宽
                String[] headers = {"ID", "Phone", "Name", "Balance", "Points", "Amount", "Type", "Time", "Payment", "Reward"};
                int[] colWidths = {4, 13, 8, 8, 6, 8, 10, 10, 10, 12};
                
                // 打印表头（居中）
                printRow(headers, colWidths);
                
                // 打印数据行（居中）
                for (String[] row : rows) {
                    printRow(row, colWidths);
                }
                
                System.out.println();
                
            } catch (Exception e) {
                System.out.println("  错误: " + e.getMessage() + "\n");
            }
        }
    }
    
    /**
     * 打印一行数据（居中对齐，固定宽度）
     */
    private static void printRow(String[] values, int[] widths) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            String value = values[i] == null ? "" : values[i];
            // 按显示宽度截取过长的内容
            while (dispWidth(value) > widths[i] && value.length() > 0) {
                value = value.substring(0, value.length() - 1);
            }
            // 居中对齐填充空格
            line.append(padCenter(value, widths[i]));
            if (i < values.length - 1) {
                line.append("  ");  // 用两个空格分隔列
            }
        }
        System.out.println(line.toString());
    }
    

    
    /**
     * 计算字符串的显示宽度（中文=2，英文数字=1）
     */
    private static int dispWidth(String s) {
        if (s == null) return 0;
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN
                || c >= '\u3000' && c <= '\u9FFF'
                || c >= '\uFF01' && c <= '\uFF60'
                || c >= '\uFFE0' && c <= '\uFFE6')
                w += 2;
            else
                w += 1;
        }
        return w;
    }

    /**
     * 按显示宽度居中填充空格
     */
    private static String padCenter(String s, int displayWidth) {
        if (s == null) s = "";
        int dw = dispWidth(s);
        int pad = displayWidth - dw;
        if (pad <= 0) return s;
        
        int leftPad = pad / 2;
        int rightPad = pad - leftPad;
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < leftPad; i++) sb.append(' ');
        sb.append(s);
        for (int i = 0; i < rightPad; i++) sb.append(' ');
        return sb.toString();
    }
}
