package com.advanced._43_lld_case_studies;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * ============================================================
 * LLD CASE STUDY: Design a Parking Lot
 * ============================================================
 *
 * PROBLEM:
 *   A multi-floor parking lot with different vehicle types (motorbike, car, truck),
 *   different slot sizes (small/medium/large), entry/exit gates, ticketing, and
 *   pricing. Support concurrent entry from multiple gates.
 *
 * WHAT INTERVIEWERS WATCH FOR:
 *   1. Requirements clarification before coding (functional + non-functional).
 *   2. Right-sized abstractions: enums for fixed sets, interfaces for strategies.
 *   3. Thread safety at the allocation boundary (this is the one concurrency bug
 *      candidates miss).
 *   4. Strategy pattern for pricing (hourly vs flat vs subscription).
 *   5. Open-closed: adding Electric/HandicappedSlot shouldn't touch allocation.
 *
 * REQUIREMENTS (clarified up-front):
 *   FUNCTIONAL:
 *   - Park/unpark vehicles; issue a ticket on entry; compute fee on exit.
 *   - Slot size compatibility: motorbikes fit any slot; cars fit medium/large;
 *     trucks only fit large.
 *   - Multiple entry/exit gates (concurrent).
 *   NON-FUNCTIONAL:
 *   - Allocation must be thread-safe (no double-booking a slot).
 *   - O(1) slot allocation / release.
 *   - Pricing pluggable (hourly today, subscription tomorrow).
 *
 * KEY DESIGN CHOICES:
 *   - `EnumMap<SlotSize, Deque<Slot>>` of FREE slots per size — O(1) poll().
 *   - `ConcurrentHashMap<ticketId, Ticket>` for active tickets.
 *   - `ReentrantLock` per floor for the allocation critical section (finer than
 *     a global lock; still safe).
 *   - Strategy interface `PricingStrategy` — not hard-coded.
 *
 * NOTE: This file is a RUNNABLE demo, not a production system. It deliberately
 * uses in-memory state and a single process.
 * ============================================================
 */
public class ParkingLotDesign {

    // =========================================================
    // DOMAIN
    // =========================================================

    enum VehicleType { MOTORBIKE, CAR, TRUCK }
    enum SlotSize    { SMALL, MEDIUM, LARGE }

    /** Compatibility: motorbike ≤ any, car ≤ medium/large, truck = large only. */
    static boolean fits(VehicleType v, SlotSize s) {
        return switch (v) {
            case MOTORBIKE -> true;
            case CAR       -> s != SlotSize.SMALL;
            case TRUCK     -> s == SlotSize.LARGE;
        };
    }

    record Vehicle(String plate, VehicleType type) {}

    /** A slot is identified by floor + number. It's not itself mutable —
     *  availability is tracked by the Floor's free queues. */
    record Slot(int floor, int number, SlotSize size) {}

    record Ticket(String id, Vehicle vehicle, Slot slot, Instant issuedAt) {}

    // =========================================================
    // PRICING STRATEGY  (Open/Closed: new pricing models plug in here)
    // =========================================================

    interface PricingStrategy {
        double calculate(Ticket ticket, Instant exitAt);
    }

    /** $2 flat + $1.5 per started hour. */
    static class HourlyPricing implements PricingStrategy {
        @Override
        public double calculate(Ticket ticket, Instant exitAt) {
            long mins = Math.max(1, Duration.between(ticket.issuedAt(), exitAt).toMinutes());
            long hours = (mins + 59) / 60; // ceil to started hour
            return 2.0 + 1.5 * hours;
        }
    }

    // =========================================================
    // FLOOR — owns its free-slot queues and allocates atomically
    // =========================================================

    static class Floor {
        final int number;
        // One free-slot queue per size → O(1) poll of smallest fitting slot
        final EnumMap<SlotSize, Deque<Slot>> freeBySize = new EnumMap<>(SlotSize.class);
        final ReentrantLock lock = new ReentrantLock();

        Floor(int number, Map<SlotSize, Integer> slotCounts) {
            this.number = number;
            int slotNum = 0;
            for (SlotSize sz : SlotSize.values()) {
                Deque<Slot> q = new ArrayDeque<>();
                int count = slotCounts.getOrDefault(sz, 0);
                for (int i = 0; i < count; i++) q.add(new Slot(number, ++slotNum, sz));
                freeBySize.put(sz, q);
            }
        }

        /** Returns the smallest free slot that FITS the vehicle. */
        Optional<Slot> allocate(VehicleType type) {
            lock.lock();
            try {
                for (SlotSize sz : SlotSize.values()) {          // SMALL → MEDIUM → LARGE
                    if (!fits(type, sz)) continue;
                    Deque<Slot> q = freeBySize.get(sz);
                    if (!q.isEmpty()) return Optional.of(q.poll());
                }
                return Optional.empty();
            } finally {
                lock.unlock();
            }
        }

        void release(Slot slot) {
            lock.lock();
            try { freeBySize.get(slot.size()).push(slot); }
            finally { lock.unlock(); }
        }

        int freeCount() {
            lock.lock();
            try { return freeBySize.values().stream().mapToInt(Deque::size).sum(); }
            finally { lock.unlock(); }
        }
    }

    // =========================================================
    // PARKING LOT — aggregate of floors + ticket registry
    // =========================================================

    static class ParkingLot {
        final List<Floor> floors;
        final Map<String, Ticket> activeTickets = new ConcurrentHashMap<>();
        final AtomicLong ticketCounter = new AtomicLong();
        final PricingStrategy pricing;

        ParkingLot(List<Floor> floors, PricingStrategy pricing) {
            this.floors = floors;
            this.pricing = pricing;
        }

        /** Tries each floor in order; returns ticket if any floor has room. */
        public Optional<Ticket> park(Vehicle vehicle) {
            for (Floor f : floors) {
                Optional<Slot> s = f.allocate(vehicle.type());
                if (s.isPresent()) {
                    Ticket t = new Ticket(
                        "T" + ticketCounter.incrementAndGet(),
                        vehicle, s.get(), Instant.now()
                    );
                    activeTickets.put(t.id(), t);
                    return Optional.of(t);
                }
            }
            return Optional.empty();  // lot full for this vehicle type
        }

        /** Releases slot and returns fee. Idempotent: unknown ticket → $0. */
        public double unpark(String ticketId, Instant exitAt) {
            Ticket t = activeTickets.remove(ticketId);
            if (t == null) return 0.0;
            floors.get(t.slot().floor() - 1).release(t.slot());
            return pricing.calculate(t, exitAt);
        }

        public int totalFree() { return floors.stream().mapToInt(Floor::freeCount).sum(); }
    }

    // =========================================================
    // DEMO
    // =========================================================
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  LLD: PARKING LOT");
        System.out.println("====================================\n");

        Floor f1 = new Floor(1, Map.of(SlotSize.SMALL, 2, SlotSize.MEDIUM, 2, SlotSize.LARGE, 1));
        Floor f2 = new Floor(2, Map.of(SlotSize.SMALL, 1, SlotSize.MEDIUM, 1, SlotSize.LARGE, 1));
        ParkingLot lot = new ParkingLot(List.of(f1, f2), new HourlyPricing());

        System.out.println("Initial free slots: " + lot.totalFree() + "\n");

        // Happy path
        Ticket bike = lot.park(new Vehicle("BIKE-1", VehicleType.MOTORBIKE)).orElseThrow();
        Ticket car  = lot.park(new Vehicle("CAR-1",  VehicleType.CAR)).orElseThrow();
        Ticket truck = lot.park(new Vehicle("TRK-1", VehicleType.TRUCK)).orElseThrow();
        System.out.println("  Parked bike  -> " + bike.slot());
        System.out.println("  Parked car   -> " + car.slot());
        System.out.println("  Parked truck -> " + truck.slot());
        System.out.println("  Free now: " + lot.totalFree() + "\n");

        // Truck can't fit in non-large; fill remaining large slot then try
        lot.park(new Vehicle("TRK-2", VehicleType.TRUCK));
        Optional<Ticket> third = lot.park(new Vehicle("TRK-3", VehicleType.TRUCK));
        System.out.println("  Third truck parked? " + third.isPresent()
                + "  (should be false — no LARGE slots)");

        // Exit → fee
        double fee = lot.unpark(bike.id(), bike.issuedAt().plus(Duration.ofMinutes(90)));
        System.out.printf("  Bike fee for 1.5h: $%.2f%n", fee);

        System.out.println("""

            ──────────────────────────────────────────────────
            TALKING POINTS YOU CAN RAISE IN THE INTERVIEW:
            - Why lock per Floor instead of per Slot? Fewer locks, still O(1)
              allocation. Per-slot CAS is overkill here.
            - Why EnumMap<SlotSize,Deque>? Cache-friendly, O(1) poll, and enum
              iteration order (SMALL→LARGE) gives best-fit allocation for free.
            - How would you make this distributed? Move slot state to Redis
              with atomic SPOP/LPUSH, or use a DB row lock per floor.
            - How to support reservations? Separate 'RESERVED' state in the
              slot; time-window check during allocate().
            - What about hot spots (one entry gate gets 90% of traffic)?
              Introduce a lock-striping strategy by hash(plate) or move to
              optimistic CAS on a per-floor availability counter.
            """);
    }
}
