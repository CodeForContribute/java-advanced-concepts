package com.advanced._56_dsa_patterns_in_java;

import java.util.*;

/**
 * ============================================================
 * DSA PATTERN: Trie (Prefix Tree)
 * ============================================================
 *
 * MULTI-WAY TREE indexed by characters. Each root→node path spells a prefix.
 * Insert / search / prefix-search in O(L) where L = key length, regardless
 * of how many words are stored.
 *
 * SPACE: up to O(total chars × alphabet). Compress (radix tree / DAWG) if it matters.
 *
 * WHEN TO REACH FOR IT:
 *   - Autocomplete / typeahead.
 *   - Dictionary lookups in word-puzzle problems.
 *   - Longest common prefix of a set of strings.
 *   - Word break / word search on grids (prune branches with no words).
 *   - Maximum XOR of two numbers — a BINARY trie over 32-bit ints.
 *
 * WHY NOT HASHSET?
 *   HashSet is O(1) for EXACT match. Trie wins for PREFIX queries and ordered
 *   traversal ("all words starting with 'pre'"), which a HashSet can't do in
 *   less than O(n).
 * ============================================================
 */
public class TrieDemo {

    static final class Trie {
        private static final int ALPHA = 26;

        private static final class Node {
            final Node[] kids = new Node[ALPHA];
            boolean terminal;
            int wordsPassingThrough;
        }

        private final Node root = new Node();

        public void insert(String word) {
            Node cur = root;
            for (char c : word.toCharArray()) {
                int i = c - 'a';
                if (cur.kids[i] == null) cur.kids[i] = new Node();
                cur = cur.kids[i];
                cur.wordsPassingThrough++;
            }
            cur.terminal = true;
        }

        public boolean contains(String word) {
            Node n = walk(word);
            return n != null && n.terminal;
        }

        public boolean startsWith(String prefix) {
            return walk(prefix) != null;
        }

        /** How many stored words start with `prefix`. */
        public int countStartingWith(String prefix) {
            Node n = walk(prefix);
            return n == null ? 0 : n.wordsPassingThrough;
        }

        /** All stored words starting with `prefix`. */
        public List<String> wordsStartingWith(String prefix) {
            Node n = walk(prefix);
            List<String> out = new ArrayList<>();
            if (n != null) dfs(n, new StringBuilder(prefix), out);
            return out;
        }

        private Node walk(String s) {
            Node cur = root;
            for (char c : s.toCharArray()) {
                cur = cur.kids[c - 'a'];
                if (cur == null) return null;
            }
            return cur;
        }

        private void dfs(Node n, StringBuilder path, List<String> out) {
            if (n.terminal) out.add(path.toString());
            for (int i = 0; i < ALPHA; i++) {
                if (n.kids[i] == null) continue;
                path.append((char) ('a' + i));
                dfs(n.kids[i], path, out);
                path.deleteCharAt(path.length() - 1);
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  DSA: TRIE (PREFIX TREE)");
        System.out.println("====================================\n");

        Trie t = new Trie();
        for (String w : List.of("apple", "app", "application", "apt", "bat", "batch"))
            t.insert(w);

        System.out.println("contains 'app'?        " + t.contains("app"));         // true
        System.out.println("contains 'appl'?       " + t.contains("appl"));        // false (prefix only)
        System.out.println("startsWith 'appl'?     " + t.startsWith("appl"));      // true
        System.out.println("countStartingWith 'ap' = " + t.countStartingWith("ap"));// 4
        System.out.println("wordsStartingWith 'ba' = " + t.wordsStartingWith("ba"));// [bat, batch]

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Array-of-26 vs HashMap<Character,Node>: array is faster
              (cache-friendly) but wastes space; map scales to Unicode.
            - Compressed trie (radix tree) collapses chains with single
              children into edge-labels — used by routing tables, jOOQ/ART.
            - Binary trie over 32-bit ints solves "max XOR pair" in O(n·32).
            """);
    }
}
