package datastructures;

public class StudentSingleLinkedDemo {
    // 学生类
    static class Student {
        private String id;    // 学号
        private String name;  // 姓名
        private double score; // 成绩

        public Student(String id, String name, double score) {
            this.id = id;
            this.name = name;
            this.score = score;
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public double getScore() {
            return score;
        }

        // 重写equals，按学号判断学生是否相等
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Student student = (Student) o;
            return id.equals(student.id);
        }

        @Override
        public String toString() {
            return "Student{学号='" + id + "', 姓名='" + name + "', 成绩=" + score + "}";
        }
    }

    // 链表节点
    static class Node {
        Student data;
        Node next;
        public Node(Student data) {
            this.data = data;
            this.next = null;
        }
    }

    // 单链表管理类
    static class StudentSingleList {
        // 头结点（哑结点，不存数据）
        private Node head = new Node(null);

        // 尾部添加学生
        public void add(Student stu) {
            Node cur = head;
            while (cur.next != null) {
                cur = cur.next;
            }
            cur.next = new Node(stu);
        }

        // 指定位置插入
        public void insert(int index, Student stu) {
            if (index < 0) {
                System.out.println("索引非法");
                return;
            }
            Node cur = head;
            for (int i = 0; i < index; i++) {
                if (cur.next == null) {
                    System.out.println("插入位置超出链表长度，插入到末尾");
                    break;
                }
                cur = cur.next;
            }
            Node newNode = new Node(stu);
            newNode.next = cur.next;
            cur.next = newNode;
        }

        // 删除学生（依靠equals按学号匹配）
        public void delete(Student stu) {
            Node cur = head;
            while (cur.next != null) {
                if (cur.next.data.equals(stu)) {
                    cur.next = cur.next.next;
                    System.out.println("删除成功：" + stu);
                    return;
                }
                cur = cur.next;
            }
            System.out.println("未找到该学生，删除失败");
        }

        // 查找学生
        public Student find(Student stu) {
            Node cur = head.next;
            while (cur != null) {
                if (cur.data.equals(stu)) {
                    return cur.data;
                }
                cur = cur.next;
            }
            return null;
        }

        // 遍历输出所有学生
        public void show() {
            if (head.next == null) {
                System.out.println("链表为空，无学生信息");
                return;
            }
            Node cur = head.next;
            while (cur != null) {
                System.out.println(cur.data);
                cur = cur.next;
            }
        }
    }

    // 主方法测试
    public static void main(String[] args) {
        StudentSingleList list = new StudentSingleList();

        Student s1 = new Student("2026001", "张三", 88.5);
        Student s2 = new Student("2026002", "李四", 92.0);
        Student s3 = new Student("2026003", "王五", 76.0);
        list.add(s1);
        list.add(s2);
        list.add(s3);

        System.out.println("====原始学生列表====");
        list.show();

        // 在索引1插入赵六
        Student s4 = new Student("2026004", "赵六", 90);
        list.insert(1, s4);
        System.out.println("\n====插入后====");
        list.show();

        // 查找李四
        Student target = new Student("2026002", "", 0);
        Student res = list.find(target);
        if(res != null){
            System.out.println("\n查找结果：" + res);
        }else{
            System.out.println("\n未找到");
        }

        // 删除李四
        list.delete(target);
        System.out.println("\n====删除李四后====");
        list.show();
    }
}
