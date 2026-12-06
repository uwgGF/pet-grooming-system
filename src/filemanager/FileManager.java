package filemanager;
import java.io.File;
import java.util.Scanner;

public class FileManager {
    private Scanner scanner = new Scanner(System.in);

    public boolean matchKeyword(File file, String[] keywords) {
        String fileName = file.getName();
        for (String key : keywords) {
            if (fileName.contains(key)) {
                return true;
            }
        }
        return false;
    }

    public boolean matchSuffix(File file, String[] suffixes) {
        String fileName = file.getName();
        for (String suf : suffixes) {
            if (fileName.endsWith(suf)) {
                return true;
            }
        }
        return false;
    }

    public void searchRecursion(File root, String[] arr, int type) {
        if (!root.exists()) {
            System.out.println("路径不存在：" + root.getAbsolutePath());
            return;
        }
        File[] files = root.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory()) {
                searchRecursion(f, arr, type);
            } else {
                boolean isMatch = false;
                if (type == 1) {
                    isMatch = matchKeyword(f, arr);
                } else if (type == 2) {
                    isMatch = matchSuffix(f, arr);
                }
                if (isMatch) {
                    System.out.println("匹配文件路径：" + f.getAbsolutePath());
                }
            }
        }
    }

    public void searchByKeyword() {
        System.out.print("请输入根目录路径：");
        String path = scanner.nextLine();
        System.out.print("请输入多个关键字，用英文逗号分隔：");
        String inputKeys = scanner.nextLine();
        String[] keys = inputKeys.split(",");

        File root = new File(path);
        searchRecursion(root, keys, 1);
    }

    public void searchBySuffix() {
        System.out.print("请输入根目录路径：");
        String path = scanner.nextLine();
        System.out.print("请输入多个后缀，用英文逗号分隔(例:.txt,.jpg)：");
        String inputSuf = scanner.nextLine();
        String[] sufs = inputSuf.split(",");

        File root = new File(path);
        searchRecursion(root, sufs, 2);
    }

    public void deleteRecursion(File target) {
        if (!target.exists()) return;
        File[] subs = target.listFiles();
        if (subs != null) {
            for (File sub : subs) {
                if (sub.isDirectory()) {
                    deleteRecursion(sub);
                } else {
                    sub.delete();
                }
            }
        }
        target.delete();
        System.out.println("已删除：" + target.getAbsolutePath());
    }

    public void deleteFileOrDir() {
        System.out.print("请输入要删除的文件/目录路径：");
        String delPath = scanner.nextLine();
        File target = new File(delPath);
        deleteRecursion(target);
    }

    public void showMenu() {
        while (true) {
            System.out.println("\n===== 文件管理工具 =====");
            System.out.println("1. 按关键字搜索文件");
            System.out.println("2. 按后缀名搜索文件");
            System.out.println("3. 删除文件/目录");
            System.out.println("0. 退出程序");
            System.out.print("请输入功能序号：");
            String opt = scanner.nextLine();

            switch (opt) {
                case "1":
                    searchByKeyword();
                    break;
                case "2":
                    searchBySuffix();
                    break;
                case "3":
                    deleteFileOrDir();
                    break;
                case "0":
                    System.out.println("程序退出");
                    scanner.close();
                    return;
                default:
                    System.out.println("输入错误，请重新选择！");
            }
        }
    }

    public static void main(String[] args) {
        FileManager manager = new FileManager();
        manager.showMenu();
    }
}