package datastructures;

// 顺序存储结构（数组）的完全二叉树
class SequentialBinaryTree {
    private int[] tree;
    private int size;
    
    public SequentialBinaryTree(int capacity) {
        tree = new int[capacity];
        size = 0;
    }
    
    // 插入节点（按层序，构建完全二叉树）
    public void insert(int value) {
        if (size < tree.length) {
            tree[size] = value;
            size++;
        }
    }
    
    // 获取左孩子索引
    public int getLeftChildIndex(int index) {
        return 2 * index + 1;
    }
    
    // 获取右孩子索引
    public int getRightChildIndex(int index) {
        return 2 * index + 2;
    }
    
    // 获取父节点索引
    public int getParentIndex(int index) {
        return (index - 1) / 2;
    }
    
    // 获取节点值
    public int getValue(int index) {
        if (index >= 0 && index < size) {
            return tree[index];
        }
        return -1;
    }
    
    // 层序遍历
    public void levelOrder() {
        System.out.print("顺序存储结构层序遍历: ");
        for (int i = 0; i < size; i++) {
            System.out.print(tree[i] + " ");
        }
        System.out.println();
    }
    
    // 前序遍历（递归）
    public void preOrder(int index) {
        if (index >= size) return;
        System.out.print(tree[index] + " ");
        preOrder(2 * index + 1);
        preOrder(2 * index + 2);
    }
    
    public void preOrder() {
        System.out.print("顺序存储结构前序遍历: ");
        preOrder(0);
        System.out.println();
    }
    
    // 打印树形结构
    public void printTree() {
        System.out.println("顺序存储结构树形表示:");
        int level = 0;
        int levelStart = 0;
        while (levelStart < size) {
            int levelEnd = (int) Math.pow(2, level + 1) - 1;
            if (levelEnd >= size) levelEnd = size - 1;
            
            for (int i = levelStart; i <= levelEnd; i++) {
                System.out.print(tree[i] + " ");
            }
            System.out.println();
            levelStart = levelEnd + 1;
            level++;
        }
    }
    
    public int getSize() {
        return size;
    }
}

// 链式存储结构的完全二叉树节点
class TreeNode {
    int value;
    TreeNode left;
    TreeNode right;
    
    public TreeNode(int value) {
        this.value = value;
        this.left = null;
        this.right = null;
    }
}

// 链式存储结构的完全二叉树
class LinkedBinaryTree {
    private TreeNode root;
    private int size;
    
    public LinkedBinaryTree() {
        root = null;
        size = 0;
    }
    
    // 按层序插入节点（构建完全二叉树）
    public void insert(int value) {
        TreeNode newNode = new TreeNode(value);
        if (root == null) {
            root = newNode;
            size++;
            return;
        }
        
        // 使用队列进行层序插入
        java.util.Queue<TreeNode> queue = new java.util.LinkedList<>();
        queue.offer(root);
        
        while (!queue.isEmpty()) {
            TreeNode current = queue.poll();
            
            if (current.left == null) {
                current.left = newNode;
                size++;
                return;
            } else {
                queue.offer(current.left);
            }
            
            if (current.right == null) {
                current.right = newNode;
                size++;
                return;
            } else {
                queue.offer(current.right);
            }
        }
    }
    
    // 前序遍历
    public void preOrder() {
        System.out.print("链式存储结构前序遍历: ");
        preOrder(root);
        System.out.println();
    }
    
    private void preOrder(TreeNode node) {
        if (node == null) return;
        System.out.print(node.value + " ");
        preOrder(node.left);
        preOrder(node.right);
    }
    
    // 中序遍历
    public void inOrder() {
        System.out.print("链式存储结构中序遍历: ");
        inOrder(root);
        System.out.println();
    }
    
    private void inOrder(TreeNode node) {
        if (node == null) return;
        inOrder(node.left);
        System.out.print(node.value + " ");
        inOrder(node.right);
    }
    
    // 后序遍历
    public void postOrder() {
        System.out.print("链式存储结构后序遍历: ");
        postOrder(root);
        System.out.println();
    }
    
    private void postOrder(TreeNode node) {
        if (node == null) return;
        postOrder(node.left);
        postOrder(node.right);
        System.out.print(node.value + " ");
    }
    
    // 层序遍历
    public void levelOrder() {
        System.out.print("链式存储结构层序遍历: ");
        if (root == null) return;
        
        java.util.Queue<TreeNode> queue = new java.util.LinkedList<>();
        queue.offer(root);
        
        while (!queue.isEmpty()) {
            TreeNode current = queue.poll();
            System.out.print(current.value + " ");
            
            if (current.left != null) {
                queue.offer(current.left);
            }
            if (current.right != null) {
                queue.offer(current.right);
            }
        }
        System.out.println();
    }
    
    // 打印树形结构
    public void printTree() {
        System.out.println("链式存储结构树形表示:");
        if (root == null) return;
        
        java.util.Queue<TreeNode> queue = new java.util.LinkedList<>();
        queue.offer(root);
        int level = 0;
        int levelSize = 1;
        
        while (!queue.isEmpty()) {
            int currentLevelSize = queue.size();
            for (int i = 0; i < currentLevelSize; i++) {
                TreeNode current = queue.poll();
                System.out.print(current.value + " ");
                
                if (current.left != null) queue.offer(current.left);
                if (current.right != null) queue.offer(current.right);
            }
            System.out.println();
            level++;
        }
    }
    
    public int getSize() {
        return size;
    }
}

public class BinaryTreeStorage {
    public static void main(String[] args) {
        System.out.println("===== 完全二叉树存储结构演示 =====");
        System.out.println("创建一个包含17个节点的完全二叉树（节点值1-17）\n");
        System.out.println("完全二叉树结构:");
        System.out.println("              1");
        System.out.println("        /         \\");
        System.out.println("      2             3");
        System.out.println("    /   \\         /   \\");
        System.out.println("   4     5       6     7");
        System.out.println("  / \\   / \\     / \\   / \\");
        System.out.println(" 8   9 10  11  12 13 14  15");
        System.out.println("/ \\");
        System.out.println("16 17\n");
        
        // 创建顺序存储结构的完全二叉树
        SequentialBinaryTree sequentialTree = new SequentialBinaryTree(17);
        for (int i = 1; i <= 17; i++) {
            sequentialTree.insert(i);
        }
        
        System.out.println("【顺序存储结构】");
        System.out.println("节点数量: " + sequentialTree.getSize());
        sequentialTree.printTree();
        sequentialTree.levelOrder();
        sequentialTree.preOrder();
        
        // 演示索引关系
        System.out.println("\n索引关系演示:");
        for (int i = 0; i < 5; i++) {
            System.out.printf("节点 %d (索引%d): 左孩子索引=%d, 右孩子索引=%d, 父节点索引=%d%n",
                sequentialTree.getValue(i), i,
                sequentialTree.getLeftChildIndex(i),
                sequentialTree.getRightChildIndex(i),
                i == 0 ? -1 : sequentialTree.getParentIndex(i));
        }
        
        // 创建链式存储结构的完全二叉树
        LinkedBinaryTree linkedTree = new LinkedBinaryTree();
        for (int i = 1; i <= 17; i++) {
            linkedTree.insert(i);
        }
        
        System.out.println("\n【链式存储结构】");
        System.out.println("节点数量: " + linkedTree.getSize());
        linkedTree.printTree();
        linkedTree.levelOrder();
        linkedTree.preOrder();
        linkedTree.inOrder();
        linkedTree.postOrder();
        
        System.out.println("\n===== 两种存储结构对比 =====");
        System.out.println("顺序存储结构:");
        System.out.println("  - 使用数组存储，空间连续");
        System.out.println("  - 适合完全二叉树");
        System.out.println("  - 通过索引计算父子节点关系");
        System.out.println("  - 空间利用率高");
        System.out.println("  - 访问速度快 O(1)");
        
        System.out.println("\n链式存储结构:");
        System.out.println("  - 使用节点和指针");
        System.out.println("  - 适合任意形态的二叉树");
        System.out.println("  - 通过指针访问子节点");
        System.out.println("  - 插入删除更灵活");
        System.out.println("  - 空间利用率相对较低（需要存储指针）");
    }
}
