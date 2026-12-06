package diary;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

public class Diary {
    private static final String BASE_PATH = "src" + File.separator + "diary" + File.separator;

    public static void writeDiary(Scanner scanner) {
        System.out.print("请输入日记本名称(无需后缀)：");
        String name = scanner.next();
        scanner.nextLine();
        File file = new File(BASE_PATH + name + ".txt");
        try {
            if (!file.exists()) {
                file.getParentFile().mkdirs();
                file.createNewFile();
                System.out.println("已创建新日记本：" + name);
            }
            if (file.length() > 0) {
                System.out.println("1.覆盖内容  2.追加内容  3.取消操作");
                int op = scanner.nextInt();
                scanner.nextLine();
                switch (op) {
                    case 1:
                        writeFile(file, scanner.nextLine(), false);
                        break;
                    case 2:
                        writeFile(file, scanner.nextLine(), true);
                        break;
                    case 3:
                        System.out.println("操作已取消");
                        break;
                    default:
                        System.out.println("无效选项");
                }
            } else {
                System.out.print("请输入日记内容：");
                writeFile(file, scanner.nextLine(), false);
            }
        } catch (IOException e) {
            System.out.println("写入失败：" + e.getMessage());
        }
    }

    private static void writeFile(File file, String content, boolean append) throws IOException {
        try (FileWriter writer = new FileWriter(file, append)) {
            writer.write(content + "\n");
            writer.flush();
            System.out.println("日记保存成功");
        }
    }

    public static void viewDiary(Scanner scanner) {
        System.out.print("请输入要查看的日记本名称：");
        String name = scanner.next();
        File file = new File(BASE_PATH + name + ".txt");
        if (!file.exists()) {
            System.out.println("日记本不存在");
            return;
        }
        if (file.length() == 0) {
            System.out.println("日记本暂无内容");
            return;
        }
        try (FileReader reader = new FileReader(file)) {
            char[] buf = new char[1024];
            int len;
            StringBuilder sb = new StringBuilder();
            while ((len = reader.read(buf)) != -1) {
                sb.append(buf, 0, len);
            }
            System.out.println("====日记内容====");
            System.out.println(sb);
        } catch (IOException e) {
            System.out.println("读取失败：" + e.getMessage());
        }
    }

    public static void modifyDiary(Scanner scanner) {
        System.out.print("请输入需要修改的日记本名称：");
        String name = scanner.next();
        scanner.nextLine();
        File file = new File(BASE_PATH + name + ".txt");
        if (!file.exists()) {
            System.out.println("日记本不存在");
            return;
        }
        if (file.length() == 0) {
            System.out.println("日记本为空，无法修改");
            return;
        }
        StringBuilder content = new StringBuilder();
        try (FileReader reader = new FileReader(file)) {
            char[] buf = new char[1024];
            int len;
            while ((len = reader.read(buf)) != -1) {
                content.append(buf, 0, len);
            }
            System.out.println("当前内容：" + content);
            String text = content.toString();
            while (true) {
                System.out.print("输入 原内容&新内容 进行替换，输入stop结束：");
                String input = scanner.nextLine();
                if ("stop".equalsIgnoreCase(input)) {
                    break;
                }
                String[] arr = input.split("&");
                if (arr.length == 2) {
                    text = text.replace(arr[0], arr[1]);
                } else {
                    System.out.println("格式错误");
                }
            }
            try (FileWriter writer = new FileWriter(file)) {
                writer.write(text);
                System.out.println("修改完成");
            }
        } catch (IOException e) {
            System.out.println("修改失败：" + e.getMessage());
        }
    }
}
