package com.advanced._15_design_patterns;

import java.util.*;

/**
 * ============================================================
 * PATTERN: Command (Behavioral)
 * ============================================================
 *
 * INTENT:
 *   Encapsulate a request as an OBJECT. Lets you parameterize clients with
 *   different requests, queue / log / retry them, and support UNDO.
 *
 * SHAPE:
 *   interface Command { void execute(); void undo(); }
 *   Client creates Command(state) → gives to Invoker → Invoker calls execute().
 *
 * WHERE YOU'VE SEEN IT IN JAVA:
 *   - Runnable / Callable — execute() without arguments, submitted to an Executor.
 *   - Swing / JavaFX Action — GUI buttons fire commands.
 *   - Undo stacks in editors, IDEs.
 *   - Job queues (Kafka tasks, background jobs) — messages ARE commands.
 *   - CQRS write side — each user intent is a Command object.
 *
 * WHY OBJECTS NOT LAMBDAS?
 *   Lambdas give you execute(). Classes give you execute() + undo() +
 *   serialization + audit trail + retry metadata. Use lambdas for fire-and-
 *   forget; use command objects when you need lifecycle or history.
 *
 * CLOSELY RELATED:
 *   - STRATEGY also wraps behavior in an object — difference is intent:
 *     Strategy picks HOW, Command captures WHAT TO DO LATER.
 *   - MEMENTO pairs with Command for snapshot-style undo.
 * ============================================================
 */
public class CommandDemo {

    // =========================================================
    // Receiver — the thing commands operate on
    // =========================================================
    static final class TextDocument {
        private final StringBuilder buf = new StringBuilder();
        void append(String s) { buf.append(s); }
        void delete(int n) { buf.delete(buf.length() - n, buf.length()); }
        @Override public String toString() { return buf.toString(); }
    }

    // =========================================================
    // Command interface with undo
    // =========================================================
    interface Command {
        void execute();
        void undo();
    }

    static final class AppendCommand implements Command {
        private final TextDocument doc;
        private final String text;
        AppendCommand(TextDocument doc, String text) { this.doc = doc; this.text = text; }
        @Override public void execute() { doc.append(text); }
        @Override public void undo() { doc.delete(text.length()); }
    }

    static final class DeleteCommand implements Command {
        private final TextDocument doc;
        private final int n;
        private String removed;                                // captured for undo
        DeleteCommand(TextDocument doc, int n) { this.doc = doc; this.n = n; }
        @Override public void execute() {
            int len = doc.buf.length();
            removed = doc.buf.substring(Math.max(0, len - n));
            doc.delete(Math.min(n, len));
        }
        @Override public void undo() { doc.append(removed); }
    }

    // =========================================================
    // Invoker — holds history, supports undo/redo
    // =========================================================
    static final class Editor {
        private final Deque<Command> history = new ArrayDeque<>();
        private final Deque<Command> redo    = new ArrayDeque<>();

        void run(Command c) {
            c.execute();
            history.push(c);
            redo.clear();                                      // new action invalidates redo
        }

        void undo() {
            if (history.isEmpty()) return;
            Command c = history.pop();
            c.undo();
            redo.push(c);
        }

        void redo() {
            if (redo.isEmpty()) return;
            Command c = redo.pop();
            c.execute();
            history.push(c);
        }
    }

    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  COMMAND");
        System.out.println("====================================\n");

        TextDocument doc = new TextDocument();
        Editor editor = new Editor();

        editor.run(new AppendCommand(doc, "Hello"));
        editor.run(new AppendCommand(doc, " World"));
        editor.run(new AppendCommand(doc, "!!"));
        System.out.println("after appends: " + doc);          // "Hello World!!"

        editor.run(new DeleteCommand(doc, 2));
        System.out.println("after delete: " + doc);           // "Hello World"

        editor.undo();
        System.out.println("undo 1:       " + doc);           // "Hello World!!"
        editor.undo();
        editor.undo();
        System.out.println("undo 3 total: " + doc);           // "Hello"
        editor.redo();
        System.out.println("redo once:    " + doc);           // "Hello World"

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS:
            - Every submitted Runnable in an Executor is a Command with no undo.
            - Serializable commands → persistent job queue. Reload + re-execute
              after restart gives you durable workflows (Temporal, Sidekiq).
            - For CQRS: Commands MUTATE, Queries READ. Separate the two side
              and you gain testability + audit.
            - Macro command: List<Command> executed as one unit, undo reverses
              all in LIFO order.
            """);
    }
}
