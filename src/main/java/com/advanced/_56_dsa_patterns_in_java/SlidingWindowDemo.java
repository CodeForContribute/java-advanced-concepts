package com.advanced._56_dsa_patterns_in_java;

import java.util.*;

/**
 * ============================================================
 * DSA PATTERN: Sliding Window
 * ============================================================
 *
 * WHEN TO SPOT THIS PATTERN:
 *   "Longest / shortest / max / min subarray or substring satisfying X"
 *   on a linear structure. Instead of O(n²) nested loops, move TWO pointers
 *   (a window) and update aggregate state incrementally.
 *
 * TWO FLAVORS:
 *   FIXED WINDOW:    window size = k. Slide by 1. Update sum on remove+add.
 *   VARIABLE WINDOW: grow right while valid, shrink left while invalid.
 *                    Typical invariant: map/counter of contents.
 *
 * COMPLEXITY: O(n) time — each element enters & leaves at most once.
 *
 * INTERVIEW FAVORITES:
 *   - Longest substring without repeating characters.
 *   - Smallest subarray with sum ≥ S.
 *   - Max in every window of size k  (→ see MonotonicDequeDemo).
 *   - Longest substring with at most K distinct chars.
 * ============================================================
 */
public class SlidingWindowDemo {

    /** Longest substring with no repeating characters. Classic LC 3. */
    static int lengthOfLongestUniqueSubstring(String s) {
        Map<Character, Integer> lastSeen = new HashMap<>();
        int left = 0, best = 0;
        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);
            if (lastSeen.containsKey(c) && lastSeen.get(c) >= left) {
                left = lastSeen.get(c) + 1;                    // jump past duplicate
            }
            lastSeen.put(c, right);
            best = Math.max(best, right - left + 1);
        }
        return best;
    }

    /** Smallest subarray length with sum ≥ target. LC 209. */
    static int minSubarrayLen(int target, int[] nums) {
        int left = 0, sum = 0, best = Integer.MAX_VALUE;
        for (int right = 0; right < nums.length; right++) {
            sum += nums[right];
            while (sum >= target) {                            // shrink while still valid
                best = Math.min(best, right - left + 1);
                sum -= nums[left++];
            }
        }
        return best == Integer.MAX_VALUE ? 0 : best;
    }

    /** Longest substring with at most K distinct characters. */
    static int longestWithAtMostKDistinct(String s, int k) {
        Map<Character, Integer> freq = new HashMap<>();
        int left = 0, best = 0;
        for (int right = 0; right < s.length(); right++) {
            freq.merge(s.charAt(right), 1, Integer::sum);
            while (freq.size() > k) {                          // invariant broken → shrink
                char lc = s.charAt(left++);
                if (freq.merge(lc, -1, Integer::sum) == 0) freq.remove(lc);
            }
            best = Math.max(best, right - left + 1);
        }
        return best;
    }

    /** Max sum of any fixed window of size k. */
    static int maxSumFixedWindow(int[] nums, int k) {
        int sum = 0;
        for (int i = 0; i < k; i++) sum += nums[i];
        int best = sum;
        for (int right = k; right < nums.length; right++) {
            sum += nums[right] - nums[right - k];              // add new, remove old
            best = Math.max(best, sum);
        }
        return best;
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  DSA: SLIDING WINDOW");
        System.out.println("====================================\n");

        System.out.println("longest unique substring 'abcabcbb' = " +
                lengthOfLongestUniqueSubstring("abcabcbb"));                    // 3
        System.out.println("min subarray len ≥ 7 in [2,3,1,2,4,3] = " +
                minSubarrayLen(7, new int[]{2,3,1,2,4,3}));                     // 2
        System.out.println("longest with ≤ 2 distinct in 'eceba' = " +
                longestWithAtMostKDistinct("eceba", 2));                        // 3
        System.out.println("max sum window k=3 of [1,4,2,10,2,3,1,0,20] = " +
                maxSumFixedWindow(new int[]{1,4,2,10,2,3,1,0,20}, 3));          // 24
    }
}
