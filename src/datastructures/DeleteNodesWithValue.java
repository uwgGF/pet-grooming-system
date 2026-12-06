package datastructures;

import java.util.Scanner;

public class DeleteNodesWithValue {
    
    // 链表节点类
    static class ListNode {
        int val;
        ListNode next;
        
        ListNode(int val) {
            this.val = val;
            this.next = null;
        }
    }
    /**
     * 删除单链表中所有值为x的结点，并返回被删除的个数
     * @param head 链表头结点
     * @param x 要删除的值
     * @return 被删除的结点个数
     */
    public static int deleteNodes(ListNode head, int x) {
        int count = 0;
        
        // 创建虚拟头结点，简化删除头结点的逻辑
        ListNode dummy = new ListNode(0);
        dummy.next = head;
        ListNode prev = dummy;
        ListNode curr = head;
        
        while (curr != null) {
            if (curr.val == x) {
                // 删除当前结点
                prev.next = curr.next;
                count++;
            } else {
                // 不删除，移动prev指针
                prev = curr;
            }
            curr = curr.next;
        }
        
        return count;
    }
    
    /**
     * 打印链表
     */
    public static void printList(ListNode head) {
        ListNode curr = head;
        while (curr != null) {
            System.out.print(curr.val);
            if (curr.next != null) {
                System.out.print(" -> ");
            }
            curr = curr.next;
        }
        System.out.println();
    }
    
    /**
     * 创建链表
     */
    public static ListNode createList(int[] arr) {
        if (arr == null || arr.length == 0) {
            return null;
        }
        ListNode head = new ListNode(arr[0]);
        ListNode curr = head;
        for (int i = 1; i < arr.length; i++) {
            curr.next = new ListNode(arr[i]);
            curr = curr.next;
        }
        return head;
    }
    
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("========== 单链表删除指定值结点 ==========");
        System.out.println("测试格式说明:");
        System.out.println("1. 第一行输入链表元素，用空格分隔，例如: 1 2 3 2 4 2 5");
        System.out.println("2. 第二行输入要删除的值，例如: 2");
        System.out.println("3. 程序会输出删除前后的链表和删除的结点个数");
        System.out.println("==========================================");
        System.out.println();
        
        System.out.print("请输入链表元素（用空格分隔）: ");
        String line = scanner.nextLine();
        String[] parts = line.trim().split("\\s+");
        
        int[] arr = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            arr[i] = Integer.parseInt(parts[i]);
        }
        
        ListNode head = createList(arr);
        
        System.out.print("请输入要删除的值: ");
        int x = scanner.nextInt();
        
        System.out.println();
        System.out.println("原始链表:");
        printList(head);
        
        int deletedCount = deleteNodes(head, x);
        
        System.out.println("删除值为 " + x + " 的结点后:");
        printList(head);
        System.out.println("被删除的结点个数: " + deletedCount);
        
        scanner.close();
    }
}
