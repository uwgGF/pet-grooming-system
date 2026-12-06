package datastructures;

public class studentseqtest {
    //学生类
    static class Student {
        private String id;
        private String name;
        private double score;

        public Student(String id, String name, double score) {
            this.id = id;
            this.name = name;
            this.score = score;
        }

        //重写equals，按学号判断相等
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Student student = (Student) o;
            return id.equals(student.id);
        }

        @Override
        public String toString() {
            return "Student{学号='" + id + "',姓名='" + name + "',成绩=" + score + "}";
        }
    }

    //顺序表类（专门用于Student）
    static class SeqList {
        private Object[] elem;
        private int n;

        public SeqList(int cap) {
            elem = new Object[cap];
            n = 0;
        }

        public int size() {
            return n;
        }

        public Student get(int i) {
            if(i<0||i>=n) throw new IndexOutOfBoundsException();
            return (Student)elem[i];
        }

        public void insert(int i, Student val) {
            if(i<0||i>n) throw new IndexOutOfBoundsException();
            if(n == elem.length) {
                Object[] temp = elem;
                elem = new Object[temp.length*2];
                System.arraycopy(temp,0,elem,0,temp.length);
            }
            for(int j=n-1;j>=i;j--) elem[j+1]=elem[j];
            elem[i]=val;
            n++;
        }

        public Student remove(int i) {
            if(i<0||i>=n) throw new IndexOutOfBoundsException();
            Student res = (Student)elem[i];
            for(int j=i;j<n-1;j++) elem[j]=elem[j+1];
            elem[n-1]=null;
            n--;
            return res;
        }

        public int search(Student key) {
            for(int i=0;i<n;i++){
                if(elem[i].equals(key)) return i;
            }
            return -1;
        }
    }
    //主方法测试
    public static void main(String[] args) {
        java.util.Scanner scanner = new java.util.Scanner(System.in);
        SeqList list = new SeqList(10);

        System.out.print("请输入学生人数：");
        int count = scanner.nextInt();
        scanner.nextLine(); // 消耗换行符

        for(int i = 0; i < count; i++) {
            System.out.println("请输入第" + (i+1) + "个学生信息：");
            System.out.print("学号：");
            String id = scanner.nextLine();
            System.out.print("姓名：");
            String name = scanner.nextLine();
            System.out.print("成绩：");
            double score = scanner.nextDouble();
            scanner.nextLine(); // 消耗换行符

            Student s = new Student(id, name, score);
            list.insert(i, s);
        }

        System.out.println("\n当前学生列表：");
        for(int i = 0; i < list.size(); i++) {
            System.out.println(list.get(i));
        }

        System.out.print("\n请输入要查找的学生学号：");
        String searchId = scanner.nextLine();
        Student findKey = new Student(searchId, "", 0);
        int pos = list.search(findKey);
        if(pos != -1) {
            System.out.println("找到学生：" + list.get(pos));
        } else {
            System.out.println("未找到该学生");
        }

        System.out.print("\n请输入要删除的学生位置：");
        int removePos = scanner.nextInt();
        if(removePos >= 0 && removePos < list.size()) {
            Student removed = list.remove(removePos);
            System.out.println("已删除：" + removed);
            System.out.println("删除后，当前元素个数：" + list.size());
        } else {
            System.out.println("位置无效");
        }

        scanner.close();
    }
}
