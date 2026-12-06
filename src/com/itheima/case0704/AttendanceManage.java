package com.itheima.case0704;

import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class AttendanceManage {
    public static void main(String[] args) {
        String sgindataFile = "src/file/sgindata.txt";
        String latedataFile = "src/file/latedata.txt";
        try {
            BufferedReader br = new BufferedReader(new FileReader(sgindataFile));
            BufferedWriter bw = new BufferedWriter(new FileWriter(latedataFile));
            DateTimeFormatter fm = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalTime time = LocalTime.of(9, 0);
            String str;
            while ((str = br.readLine()) != null) {
                String[] data = str.split("\t");
                LocalDateTime ld = LocalDateTime.parse(data[1], fm);
                LocalTime lt = ld.toLocalTime();
                if (lt.isAfter(time)) {
                    bw.write(str);
                    bw.newLine();
                }
            }
            bw.close();
            br.close();
            System.out.println("异常签到统计完成！");
            System.out.println("异常记录已保存到: " + latedataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
