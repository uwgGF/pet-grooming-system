package datastructures;

/**
 * 以二叉链表作为存储结构，求二叉树的深度。
 * 二叉链表节点结构：data + lchild + rchild
 */
public class BinaryTreeDepth {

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
     * 递归求深度：深度 = max(左子树深度, 右子树深度) + 1
     * 空树深度为 0
     */
    public static int depth(BiTreeNode root) {
        if (root == null) {
            return 0;
        }
        int leftDepth = depth(root.lchild);
        int rightDepth = depth(root.rchild);
        return Math.max(leftDepth, rightDepth) + 1;
    }

    /**
     * 构造测试二叉树：
     *          1
     *        /   \
     *       2     3
     *      / \     \
     *     4   5     6
     *        /
     *       7
     * 深度为 4
     */
    public static BiTreeNode buildTree() {
        BiTreeNode root = new BiTreeNode(1);
        root.lchild = new BiTreeNode(2);
        root.rchild = new BiTreeNode(3);
        root.lchild.lchild = new BiTreeNode(4);
        root.lchild.rchild = new BiTreeNode(5);
        root.rchild.rchild = new BiTreeNode(6);
        root.lchild.rchild.lchild = new BiTreeNode(7);
        return root;
    }

    public static void main(String[] args) {
        BiTreeNode root = buildTree();
        System.out.println("二叉树深度: " + depth(root));

        // 空树测试
        System.out.println("空树深度: " + depth(null));
    }
}
