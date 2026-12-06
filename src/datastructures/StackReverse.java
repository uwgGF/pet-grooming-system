package datastructures;

public class StackReverse {
    private int[] data;
    private int top;
    private int capacity;

    public StackReverse(int capacity) {
        this.capacity = capacity;
        this.data = new int[capacity];
        this.top = -1;
    }

    // 入栈
    public void push(int value) {
        if (top == capacity - 1) {
            throw new RuntimeException("Stack is full");
        }
        data[++top] = value;
    }

    // 出栈
    public int pop() {
        if (isEmpty()) {
            throw new RuntimeException("Stack is empty");
        }
        return data[top--];
    }

    // 查看栈顶元素
    public int peek() {
        if (isEmpty()) {
            throw new RuntimeException("Stack is empty");
        }
        return data[top];
    }

    // 判断栈是否为空
    public boolean isEmpty() {
        return top == -1;
    }

    // 逆置栈（只能使用栈的基本操作）
    public void reverse() {
        if (isEmpty()) {
            return;
        }

        // 使用递归方式逆置栈
        // 先弹出所有元素，然后按相反顺序压入
        reverseRecursive();
    }

    private void reverseRecursive() {
        if (isEmpty()) {
            return;
        }

        // 弹出栈顶元素
        int temp = pop();

        // 递归处理剩余元素
        reverseRecursive();

        // 将元素压入栈底
        insertAtBottom(temp);
    }

    // 将元素插入栈底
    private void insertAtBottom(int value) {
        if (isEmpty()) {
            push(value);
            return;
        }

        // 弹出栈顶元素
        int temp = pop();

        // 递归处理剩余元素
        insertAtBottom(value);

        // 将原来的栈顶元素压回
        push(temp);
    }

    // 打印栈（从栈顶到栈底）
    public void printStack() {
        System.out.print("栈顶 -> 栈底: ");
        for (int i = top; i >= 0; i--) {
            System.out.print(data[i]);
            if (i > 0) {
                System.out.print(" -> ");
            }
        }
        System.out.println();
    }

    public static void main(String[] args) {
        // 创建栈并初始化：栈顶到栈底依次是1、2、3、4
        StackReverse stack = new StackReverse(10);
        stack.push(4);
        stack.push(3);
        stack.push(2);
        stack.push(1);

        System.out.println("逆置前的栈:");
        stack.printStack();

        // 逆置栈
        stack.reverse();

        System.out.println("逆置后的栈:");
        stack.printStack();
    }
}
