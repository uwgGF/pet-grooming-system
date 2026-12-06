package datastructures;

import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;

public class LevelOrderTraversal {

    // 二叉链表节点
    static class BiTreeNode {
        int data;
        BiTreeNode lchild;
        BiTreeNode rchild;

        BiTreeNode(int data) {
            this.data = data;
            this.lchild = null;
            this.rchild = null;
        }
    }

    /**
     * 按层次顺序（广度优先）遍历二叉树
     * 借助队列实现：先入队根节点，出队一个节点就访问它，
     * 并把它的左、右孩子依次入队，如此反复直到队列为空。
     */
    public static void levelOrder(BiTreeNode root) {
        if (root == null) {
            return;
        }
        Queue<BiTreeNode> queue = new LinkedList<>();
        queue.offer(root); // 根节点入队
        while (!queue.isEmpty()) {
            BiTreeNode node = queue.poll(); // 出队一个节点
            System.out.print(node.data + " "); // 访问该节点
            if (node.lchild != null) {
                queue.offer(node.lchild); // 左孩子入队
            }
            if (node.rchild != null) {
                queue.offer(node.rchild); // 右孩子入队
            }
        }
    }

    /**
     * 根据用户输入的前序遍历序列构造二叉树。
     * 输入格式：空格分隔的整数序列，0 表示空节点（假设数据中不含 0）。
     * 例如测试树的前序序列为：
     * 1 2 4 0 0 5 7 0 0 0 3 0 6 0 0
     *
     * 构造规则（递归）：
     * 读一个数 -> 若为 0 或序列已读完则返回 null；
     * 否则创建节点，先递归构造左子树，再递归构造右子树。
     * 序列读完后剩余位置自动按空节点处理，不会阻塞等待输入。
     */
    public static BiTreeNode createTree(String[] tokens, int[] index) {
        if (index[0] >= tokens.length) {
            return null; // 序列已读完，剩余位置视为空节点
        }
        int val = Integer.parseInt(tokens[index[0]++]);
        if (val == 0) {
            return null;
        }
        BiTreeNode node = new BiTreeNode(val);
        node.lchild = createTree(tokens, index); // 构造左子树
        node.rchild = createTree(tokens, index); // 构造右子树
        return node;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("请输入二叉树的前序遍历序列（空格分隔，0 表示空节点），输入完按回车：");
        System.out.println("例如：1 2 4 0 0 5 7 0 0 0 3 0 6 0 0");
        String line = scanner.nextLine(); // 一次性读入整行
        BiTreeNode root = null;
        if (!line.trim().isEmpty()) {
            String[] tokens = line.trim().split("\\s+");
            root = createTree(tokens, new int[]{0});
        }
        System.out.println("层次遍历结果: ");
        levelOrder(root);
        System.out.println();
        scanner.close();
    }
}
