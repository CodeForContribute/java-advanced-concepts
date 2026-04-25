package com.advanced._43_lld_case_studies;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * ============================================================
 * LLD CASE STUDY: Splitwise / Expense Splitter
 * ============================================================
 *
 * PROBLEM:
 *   Users add expenses ("Alice paid $120 for dinner with Bob, Carol, Dave").
 *   System tracks who owes whom. Support EQUAL, EXACT, and PERCENT splits.
 *   Query: "what's the balance between X and Y?" / "who owes me?"
 *
 * WHY INTERVIEWERS LOVE IT:
 *   - Clean modelling challenge (User, Expense, Split, Group).
 *   - Strategy pattern for split types.
 *   - MONEY handling — BigDecimal, not double. Always rounded to 2 dp.
 *   - Settlement / simplification algorithm is a neat bonus.
 *
 * CORE DATA STRUCTURE:
 *   balances[a][b] = net amount A owes B (negative = B owes A).
 *   Equivalent to a sparse debt graph.
 *
 * MINIMIZE CASH FLOW (classic follow-up):
 *   Given the debt graph, produce the MINIMUM set of transactions to settle.
 *   Greedy: pick max creditor and max debtor, settle min(|c|, |d|), repeat.
 *   This is NP-hard in general but the greedy is "good enough" and widely used.
 * ============================================================
 */
public class SplitwiseDesign {

    private static final RoundingMode RM = RoundingMode.HALF_EVEN;
    private static final int SCALE = 2;

    // =========================================================
    // DOMAIN
    // =========================================================
    record User(String id, String name) {}

    enum SplitType { EQUAL, EXACT, PERCENT }

    /** A share of the bill assigned to one user. */
    record Share(User user, BigDecimal amount) {}

    /** An expense = who paid, total amount, split strategy, per-user shares. */
    record Expense(User paidBy, BigDecimal total, SplitType type, List<Share> shares) {
        Expense {
            // Validate shares sum to total (tolerance 1 cent for rounding)
            BigDecimal sum = shares.stream().map(Share::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (sum.subtract(total).abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new IllegalArgumentException("Shares " + sum + " != total " + total);
            }
        }
    }

    // =========================================================
    // SPLIT STRATEGY
    // =========================================================
    interface SplitStrategy {
        List<Share> split(BigDecimal total, List<User> users, List<BigDecimal> inputs);
    }

    static final class EqualSplit implements SplitStrategy {
        @Override
        public List<Share> split(BigDecimal total, List<User> users, List<BigDecimal> inputs) {
            BigDecimal per = total.divide(BigDecimal.valueOf(users.size()), SCALE, RM);
            List<Share> out = new ArrayList<>();
            BigDecimal accumulated = BigDecimal.ZERO;
            for (int i = 0; i < users.size() - 1; i++) {
                out.add(new Share(users.get(i), per));
                accumulated = accumulated.add(per);
            }
            // Last user absorbs rounding remainder so sum == total exactly
            out.add(new Share(users.getLast(), total.subtract(accumulated)));
            return out;
        }
    }

    static final class ExactSplit implements SplitStrategy {
        @Override
        public List<Share> split(BigDecimal total, List<User> users, List<BigDecimal> amounts) {
            if (users.size() != amounts.size()) throw new IllegalArgumentException();
            List<Share> out = new ArrayList<>();
            for (int i = 0; i < users.size(); i++) out.add(new Share(users.get(i), amounts.get(i)));
            return out;
        }
    }

    static final class PercentSplit implements SplitStrategy {
        @Override
        public List<Share> split(BigDecimal total, List<User> users, List<BigDecimal> pct) {
            BigDecimal sum = pct.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            if (sum.compareTo(new BigDecimal("100")) != 0)
                throw new IllegalArgumentException("Percents must sum to 100");
            List<Share> out = new ArrayList<>();
            BigDecimal accumulated = BigDecimal.ZERO;
            for (int i = 0; i < users.size() - 1; i++) {
                BigDecimal amt = total.multiply(pct.get(i))
                        .divide(new BigDecimal("100"), SCALE, RM);
                out.add(new Share(users.get(i), amt));
                accumulated = accumulated.add(amt);
            }
            out.add(new Share(users.getLast(), total.subtract(accumulated)));
            return out;
        }
    }

    // =========================================================
    // BALANCE SHEET — debts[a][b] = amount A owes B
    // =========================================================
    static class BalanceSheet {
        private final Map<String, Map<String, BigDecimal>> debts = new HashMap<>();

        public void addExpense(Expense e) {
            for (Share s : e.shares()) {
                if (s.user().equals(e.paidBy())) continue;    // payer "owes themself" — skip
                owe(s.user().id(), e.paidBy().id(), s.amount());
            }
        }

        private void owe(String debtor, String creditor, BigDecimal amount) {
            // Net against reverse debt first
            BigDecimal reverse = debts.getOrDefault(creditor, Map.of())
                                      .getOrDefault(debtor, BigDecimal.ZERO);
            if (reverse.signum() > 0) {
                if (reverse.compareTo(amount) >= 0) {
                    debts.get(creditor).put(debtor, reverse.subtract(amount));
                    return;
                }
                debts.get(creditor).put(debtor, BigDecimal.ZERO);
                amount = amount.subtract(reverse);
            }
            debts.computeIfAbsent(debtor, k -> new HashMap<>())
                 .merge(creditor, amount, BigDecimal::add);
        }

        /** amount X owes Y, negative if Y owes X. */
        public BigDecimal balance(String x, String y) {
            BigDecimal xOwesY = debts.getOrDefault(x, Map.of()).getOrDefault(y, BigDecimal.ZERO);
            BigDecimal yOwesX = debts.getOrDefault(y, Map.of()).getOrDefault(x, BigDecimal.ZERO);
            return xOwesY.subtract(yOwesX);
        }

        /** Minimum-cashflow settlement: greedy on extreme credit/debit. */
        public List<String> simplify() {
            Map<String, BigDecimal> net = new HashMap<>();
            for (var a : debts.entrySet())
                for (var b : a.getValue().entrySet()) {
                    net.merge(a.getKey(), b.getValue().negate(), BigDecimal::add);
                    net.merge(b.getKey(), b.getValue(), BigDecimal::add);
                }
            List<String> out = new ArrayList<>();
            while (true) {
                String creditor = null, debtor = null;
                BigDecimal maxCred = BigDecimal.ZERO, maxDebt = BigDecimal.ZERO;
                for (var e : net.entrySet()) {
                    if (e.getValue().compareTo(maxCred) > 0) { maxCred = e.getValue(); creditor = e.getKey(); }
                    if (e.getValue().compareTo(maxDebt) < 0) { maxDebt = e.getValue(); debtor = e.getKey(); }
                }
                if (creditor == null || debtor == null ||
                    maxCred.compareTo(new BigDecimal("0.01")) < 0) break;
                BigDecimal amt = maxCred.min(maxDebt.negate()).setScale(SCALE, RM);
                out.add(debtor + " pays " + creditor + " $" + amt);
                net.merge(creditor, amt.negate(), BigDecimal::add);
                net.merge(debtor,   amt,          BigDecimal::add);
            }
            return out;
        }
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  LLD: SPLITWISE");
        System.out.println("====================================\n");

        User alice = new User("u1", "Alice");
        User bob   = new User("u2", "Bob");
        User carol = new User("u3", "Carol");
        User dave  = new User("u4", "Dave");
        List<User> group = List.of(alice, bob, carol, dave);

        BalanceSheet sheet = new BalanceSheet();

        // Alice paid $120 for dinner, split equally among all four ($30 each)
        List<Share> dinner = new EqualSplit().split(new BigDecimal("120.00"), group, List.of());
        sheet.addExpense(new Expense(alice, new BigDecimal("120.00"), SplitType.EQUAL, dinner));

        // Bob paid $40 for cab; only Carol and Dave used it (exact split $20/$20)
        List<Share> cab = new ExactSplit().split(
                new BigDecimal("40.00"), List.of(carol, dave),
                List.of(new BigDecimal("20.00"), new BigDecimal("20.00")));
        sheet.addExpense(new Expense(bob, new BigDecimal("40.00"), SplitType.EXACT, cab));

        // Carol paid $100 for concert tickets, percent split 40/30/30 among Alice/Bob/Dave
        List<Share> concert = new PercentSplit().split(
                new BigDecimal("100.00"), List.of(alice, bob, dave),
                List.of(new BigDecimal("40"), new BigDecimal("30"), new BigDecimal("30")));
        sheet.addExpense(new Expense(carol, new BigDecimal("100.00"), SplitType.PERCENT, concert));

        System.out.println("Pairwise balances (X owes Y):");
        for (User x : group) for (User y : group) if (!x.equals(y)) {
            BigDecimal b = sheet.balance(x.id(), y.id());
            if (b.signum() > 0)
                System.out.printf("  %s owes %s $%s%n", x.name(), y.name(), b);
        }

        System.out.println("\nMinimum-cashflow settlement:");
        sheet.simplify().forEach(s -> System.out.println("  " + s));

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - BigDecimal with HALF_EVEN + scale 2 avoids floating-point drift.
              Double for money is an interview red flag.
            - Why netting in owe()? Avoids "A owes B $10 AND B owes A $10"
              ghost debt — the graph stays minimal.
            - simplify() is a greedy approximation of the NP-hard minimum-
              cashflow problem. For a group of ~10, greedy is optimal in practice.
            - How to extend to GROUPS? Add a Group aggregate that owns
              expenses and restricts users; queries scope by groupId.
            - Persistence: expenses are append-only events; balances are a
              projection (event-sourcing). For recovery, replay events.
            - Concurrency: per-user lock on balance updates, or serialize all
              writes via a single event log (Kafka topic, one partition per group).
            """);
    }
}
