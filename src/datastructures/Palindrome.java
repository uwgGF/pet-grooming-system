package datastructures;

import java.util.Stack;

public class Palindrome {
    
    public static boolean isPalindrome(String s) {
        if (s == null) {
            return false;
        }
        
        int left = 0;
        int right = s.length() - 1;
        
        while (left < right) {
            if (s.charAt(left) != s.charAt(right)) {
                return false;
            }
            left++;
            right--;
        }
        
        return true;
    }
    
    public static boolean isPalindromeIgnoreCase(String s) {
        if (s == null) {
            return false;
        }
        
        String lower = s.toLowerCase();
        int left = 0;
        int right = lower.length() - 1;
        
        while (left < right) {
            if (lower.charAt(left) != lower.charAt(right)) {
                return false;
            }
            left++;
            right--;
        }
        
        return true;
    }
    
    public static boolean isPalindromeIgnoreNonAlphanumeric(String s) {
        if (s == null) {
            return false;
        }
        
        String cleaned = s.toLowerCase().replaceAll("[^a-z0-9]", "");
        int left = 0;
        int right = cleaned.length() - 1;
        
        while (left < right) {
            if (cleaned.charAt(left) != cleaned.charAt(right)) {
                return false;
            }
            left++;
            right--;
        }
        
        return true;
    }
    
    public static boolean isPalindromeUsingStack(String s) {
        if (s == null) {
            return false;
        }
        
        Stack<Character> stack = new Stack<>();
        
        int mid = s.length() / 2;
        for (int i = 0; i < mid; i++) {
            stack.push(s.charAt(i));
        }
        
        int start = (s.length() % 2 == 0) ? mid : mid + 1;
        
        for (int i = start; i < s.length(); i++) {
            if (stack.isEmpty() || stack.pop() != s.charAt(i)) {
                return false;
            }
        }
        
        return true;
    }
    
    public static void main(String[] args) {
        String[] testCases = {
            "abcecba",
            "abcd"
        };
        
        
        for (String test : testCases) {
            boolean result = isPalindromeUsingStack(test);
            if (result) {
                System.out.printf("'%s' 是回文字符串%n", test);
            } else {
                System.out.printf("'%s' 不是回文字符串%n", test);
            }
        }
    }
}
