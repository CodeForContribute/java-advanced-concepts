package com.advanced._56_dsa_patterns_in_java;

import java.util.*;

/**
 * ============================================================
 * DSA PATTERN: Monotonic Deque / Stack
 * ============================================================
 *
 * THE IDEA:
 *   Maintain a deque/stack whose elements are in strictly increasing (or
 *   decreasing) order. When you add a new element, POP everything that
 *   violates the monotonicity BEFORE pushing.
 *
 * WHY IT'S FAST:
 *   Each element is pushed and popped at most ONCE → O(n) amortized for
 *   problems that look like O(n·k).
 *
 * WHEN TO REACH FOR IT:
 *   - "Next greater / smaller element"           → MONOTONIC STACK
 *   - "Max / min in every window of size k"      → MONOTONIC DEQUE
 *   - "Largest rectangle in histogram"           → MONOTONIC STACK
 *   - "Trapping rain water"                      → MONOTONIC STACK (or two pointers)
 *   - "Sum of subarray minimums / maximums"      → MONOTONIC STACK + contribution trick
 *
 * INVARIANT TO STATE OUT LOUD:
 *   "The deque stores INDICES whose values are in decreasing order. The front
 *    is the current window maximum."
 * ============================================================
 */
public class MonotonicDequeDemo {

    /** Sliding window MAX. LC 239 — template problem for monotonic deque. */
    static int[] maxSlidingWindow(int[] nums, int k) {
        int n = nums.length;
        int[] result = new int[n - k + 1];
        Deque<Integer> dq = new ArrayDeque<>();                // stores indices

        for (int i = 0; i < n; i++) {
            // Drop indices that have slid out of the window
            if (!dq.isEmpty() && dq.peekFirst() <= i - k) dq.pollFirst();
            // Maintain DECREASING order: pop anything ≤ current value
            while (!dq.isEmpty() && nums[dq.peekLast()] < nums[i]) dq.pollLast();
            dq.offerLast(i);
            if (i >= k - 1) result[i - k + 1] = nums[dq.peekFirst()];
        }
        return result;
    }

    /** Next greater element for each index. -1 if none. LC 496 / 503 pattern. */
    static int[] nextGreater(int[] nums) {
        int[] res = new int[nums.length];
        Arrays.fill(res, -1);
        Deque<Integer> stack = new ArrayDeque<>();             // stores indices; nums decreasing
        for (int i = 0; i < nums.length; i++) {
            while (!stack.isEmpty() && nums[stack.peek()] < nums[i]) {
                res[stack.pop()] = nums[i];
            }
            stack.push(i);
        }
        return res;
    }

    /** Largest rectangle in histogram. LC 84. */
    static int largestRectangle(int[] heights) {
        int n = heights.length, best = 0;
        Deque<Integer> stack = new ArrayDeque<>();
        for (int i = 0; i <= n; i++) {
            int h = (i == n) ? 0 : heights[i];
            while (!stack.isEmpty() && heights[stack.peek()] > h) {
                int top = stack.pop();
                int left = stack.isEmpty() ? -1 : stack.peek();
                best = Math.max(best, heights[top] * (i - left - 1));
            }
            stack.push(i);
        }
        return best;
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  DSA: MONOTONIC DEQUE / STACK");
        System.out.println("====================================\n");

        System.out.println("maxSlidingWindow([1,3,-1,-3,5,3,6,7], k=3) = " +
                Arrays.toString(maxSlidingWindow(new int[]{1,3,-1,-3,5,3,6,7}, 3)));  // [3,3,5,5,6,7]
        System.out.println("nextGreater([2,1,2,4,3]) = " +
                Arrays.toString(nextGreater(new int[]{2,1,2,4,3})));                  // [4,2,4,-1,-1]
        System.out.println("largestRectangle([2,1,5,6,2,3]) = " +
                largestRectangle(new int[]{2,1,5,6,2,3}));                            // 10
    }
}
