package com.advanced._56_dsa_patterns_in_java;

import java.util.*;

/**
 * ============================================================
 * DSA PATTERN: Union-Find (Disjoint Set Union)
 * ============================================================
 *
 * MAINTAINS A PARTITION OF N ELEMENTS INTO DISJOINT SETS. Two operations:
 *   find(x)     — the "representative" of x's set.
 *   union(x,y)  — merge x's and y's sets.
 *
 * WITH BOTH PATH COMPRESSION AND UNION BY RANK/SIZE:
 *   Effectively O(α(n)) per operation (inverse Ackermann; ~4 for any practical n).
 *
 * WHEN TO REACH FOR IT:
 *   - Connected components in an undirected graph (dynamic, as edges arrive).
 *   - Kruskal's MST.
 *   - Detecting cycles in an undirected graph while building it.
 *   - Friend circles, network connectivity, account merges.
 *   - Offline processing where edges/queries come in any order.
 *
 * WHY NOT BFS/DFS?
 *   Works for static graphs. For DYNAMIC edge additions, union-find is faster
 *   and simpler. For edge DELETIONS, neither works cleanly; use offline tricks
 *   or link-cut trees.
 * ============================================================
 */
public class UnionFindDemo {

    static final class DSU {
        private final int[] parent;
        private final int[] rank;
        private int components;

        DSU(int n) {
            parent = new int[n];
            rank = new int[n];
            for (int i = 0; i < n; i++) parent[i] = i;
            components = n;
        }

        /** Find with PATH COMPRESSION (iterative, no stack risk). */
        int find(int x) {
            int root = x;
            while (parent[root] != root) root = parent[root];
            // Second pass compresses the path
            while (parent[x] != root) {
                int next = parent[x];
                parent[x] = root;
                x = next;
            }
            return root;
        }

        /** Union by RANK. Returns true if a merge happened. */
        boolean union(int a, int b) {
            int ra = find(a), rb = find(b);
            if (ra == rb) return false;
            if (rank[ra] < rank[rb]) { parent[ra] = rb; }
            else if (rank[ra] > rank[rb]) { parent[rb] = ra; }
            else { parent[rb] = ra; rank[ra]++; }
            components--;
            return true;
        }

        boolean connected(int a, int b) { return find(a) == find(b); }
        int components() { return components; }
    }

    /** Number of connected components given n nodes and a list of edges. LC 323. */
    static int countComponents(int n, int[][] edges) {
        DSU dsu = new DSU(n);
        for (int[] e : edges) dsu.union(e[0], e[1]);
        return dsu.components();
    }

    /** Kruskal's MST: min total weight. Edge = {u, v, weight}. */
    static int minimumSpanningTree(int n, int[][] edges) {
        Arrays.sort(edges, Comparator.comparingInt(e -> e[2]));
        DSU dsu = new DSU(n);
        int total = 0, picked = 0;
        for (int[] e : edges) {
            if (dsu.union(e[0], e[1])) {
                total += e[2];
                if (++picked == n - 1) break;
            }
        }
        return picked == n - 1 ? total : -1;                   // -1 = not connected
    }

    /** Detect cycle in UNDIRECTED graph. */
    static boolean hasCycleUndirected(int n, int[][] edges) {
        DSU dsu = new DSU(n);
        for (int[] e : edges) if (!dsu.union(e[0], e[1])) return true;
        return false;
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  DSA: UNION-FIND (DSU)");
        System.out.println("====================================\n");

        int[][] edges = {{0,1}, {1,2}, {3,4}};
        System.out.println("components of 5 nodes with " + Arrays.deepToString(edges) +
                " = " + countComponents(5, edges));            // 2

        int[][] wEdges = {{0,1,1},{1,2,4},{0,2,3},{2,3,2},{3,4,5}};
        System.out.println("MST weight = " + minimumSpanningTree(5, wEdges));    // 1+3+2+5=11

        int[][] cyc = {{0,1},{1,2},{2,0}};
        System.out.println("cycle? " + hasCycleUndirected(3, cyc));              // true
    }
}
