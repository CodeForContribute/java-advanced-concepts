package com.advanced._42_testing;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;
import static org.mockito.Mockito.*;

/**
 * ============================================================
 * TOPIC: Testing — JUnit 5 & Mockito
 * ============================================================
 *
 * THEORY:
 * -------
 * Testing is not just about catching bugs. Well-written tests:
 *   - Document the expected behaviour of code
 *   - Enable fearless refactoring (safety net)
 *   - Drive better API design (if it's hard to test, it's hard to use)
 *   - Catch regressions automatically
 *
 * JUNIT 5 ARCHITECTURE (3 sub-projects):
 *   JUnit Platform    → launcher infrastructure (IDE, Maven, Gradle)
 *   JUnit Jupiter     → the new @Test API + extension model
 *   JUnit Vintage     → runs old JUnit 4 tests on the new platform
 *
 * JUNIT 5 KEY ANNOTATIONS:
 * ┌──────────────────────┬──────────────────────────────────────────────┐
 * │ Annotation           │ Purpose                                      │
 * ├──────────────────────┼──────────────────────────────────────────────┤
 * │ @Test                │ Marks a test method                          │
 * │ @BeforeEach          │ Run before each test method                  │
 * │ @AfterEach           │ Run after each test method                   │
 * │ @BeforeAll           │ Run once before all tests in class (static)  │
 * │ @AfterAll            │ Run once after all tests in class (static)   │
 * │ @Disabled            │ Skip a test (with reason)                    │
 * │ @DisplayName         │ Human-readable test name                     │
 * │ @Nested              │ Inner class grouping related tests            │
 * │ @ParameterizedTest   │ Run test with different input sets            │
 * │ @RepeatedTest        │ Run test N times                              │
 * │ @TestMethodOrder     │ Control test execution order                  │
 * │ @Tag                 │ Group tests for selective execution           │
 * │ @Timeout             │ Fail test if it exceeds duration              │
 * └──────────────────────┴──────────────────────────────────────────────┘
 *
 * MOCKITO KEY CONCEPTS:
 * ┌──────────────────────┬──────────────────────────────────────────────┐
 * │ Concept              │ Description                                  │
 * ├──────────────────────┼──────────────────────────────────────────────┤
 * │ Mock                 │ Fake object; all methods return defaults       │
 * │ Stub                 │ Configure mock to return specific values       │
 * │ Spy                  │ Wrap real object; selectively stub/verify     │
 * │ Verify               │ Assert a method was called (how many times)   │
 * │ Captor               │ Capture arguments passed to mock methods      │
 * │ @InjectMocks         │ Create instance and inject @Mock fields       │
 * └──────────────────────┴──────────────────────────────────────────────┘
 *
 * Key concepts covered:
 *   1. Basic JUnit 5 tests + lifecycle
 *   2. Assertions (all forms)
 *   3. Parameterized tests
 *   4. Nested test classes
 *   5. Assumptions
 *   6. Exception testing
 *   7. Timeout tests
 *   8. Mockito mocks + stubs
 *   9. Mockito verification
 *   10. Argument captors
 *   11. Spy objects
 *   12. @InjectMocks
 * ============================================================
 */

// =========================================================
// PRODUCTION CODE (what we're testing)
// =========================================================

class BankAccount {
    private final String owner;
    private double balance;
    private final TransactionRepository repo;

    BankAccount(String owner, double initialBalance, TransactionRepository repo) {
        if (initialBalance < 0) throw new IllegalArgumentException("Initial balance cannot be negative");
        this.owner = owner;
        this.balance = initialBalance;
        this.repo = repo;
    }

    void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Deposit amount must be positive");
        balance += amount;
        repo.save(new Transaction("DEPOSIT", amount));
    }

    void withdraw(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Withdraw amount must be positive");
        if (amount > balance) throw new IllegalStateException("Insufficient funds");
        balance -= amount;
        repo.save(new Transaction("WITHDRAW", amount));
    }

    double getBalance() { return balance; }
    String getOwner()   { return owner; }
}

interface TransactionRepository {
    void save(Transaction tx);
    List<Transaction> findAll();
}

record Transaction(String type, double amount) {}

class Calculator {
    int add(int a, int b) { return a + b; }
    int subtract(int a, int b) { return a - b; }
    int multiply(int a, int b) { return a * b; }
    double divide(int a, int b) {
        if (b == 0) throw new ArithmeticException("Division by zero");
        return (double) a / b;
    }
    boolean isPrime(int n) {
        if (n < 2) return false;
        for (int i = 2; i <= Math.sqrt(n); i++) {
            if (n % i == 0) return false;
        }
        return true;
    }
}

// =========================================================
// TEST CLASSES
// =========================================================

// =========================================================
// 1. BASIC TESTS + LIFECYCLE
// =========================================================
@DisplayName("Calculator Tests")
class CalculatorTest {

    private Calculator calc;

    @BeforeAll
    static void setUpOnce() {
        // Runs ONCE before all tests — good for expensive setup (DB init, etc.)
        System.out.println("  [BeforeAll] Calculator test suite starting");
    }

    @BeforeEach
    void setUp() {
        // Runs before EACH test — ensures a fresh state per test
        calc = new Calculator();
    }

    @AfterEach
    void tearDown() {
        // Runs after EACH test — clean up resources
        // System.out.println("  [AfterEach] Test finished");
    }

    @AfterAll
    static void tearDownOnce() {
        System.out.println("  [AfterAll] Calculator test suite done");
    }

    // --------------------------------------------------------
    // 2. ASSERTIONS
    // --------------------------------------------------------
    @Test
    @DisplayName("add() returns sum of two integers")
    void testAdd() {
        // Arrange → Act → Assert (AAA pattern)
        int result = calc.add(3, 5);

        // Basic assertions
        assertEquals(8, result, "3 + 5 should equal 8");
        assertNotEquals(9, result);
        assertTrue(result > 0);
        assertFalse(result < 0);
    }

    @Test
    @DisplayName("Multiple assertions — assertAll groups them")
    void testMultipleAssertions() {
        // assertAll: runs ALL assertions even if some fail
        // (unlike sequential asserts which stop at first failure)
        assertAll("calculator operations",
            () -> assertEquals(5,  calc.add(2, 3),      "2+3"),
            () -> assertEquals(1,  calc.subtract(4, 3), "4-3"),
            () -> assertEquals(12, calc.multiply(3, 4), "3*4"),
            () -> assertEquals(2.5, calc.divide(5, 2),  0.0001, "5/2")
        );
    }

    @Test
    @DisplayName("divide() throws ArithmeticException on division by zero")
    void testDivideByZero() {
        // assertThrows: verify that the code throws the expected exception
        ArithmeticException ex = assertThrows(
            ArithmeticException.class,
            () -> calc.divide(10, 0)
        );
        assertEquals("Division by zero", ex.getMessage());
    }

    @Test
    @DisplayName("assertDoesNotThrow — verify no exception")
    void testNoException() {
        assertDoesNotThrow(() -> calc.divide(10, 2));
    }

    // --------------------------------------------------------
    // 3. PARAMETERIZED TESTS
    // --------------------------------------------------------
    @ParameterizedTest
    @DisplayName("isPrime() with various inputs")
    @ValueSource(ints = { 2, 3, 5, 7, 11, 13, 17, 97 })
    void testIsPrime(int n) {
        assertTrue(calc.isPrime(n), n + " should be prime");
    }

    @ParameterizedTest
    @DisplayName("isPrime() returns false for non-primes")
    @ValueSource(ints = { 0, 1, 4, 6, 8, 9, 15, 100 })
    void testIsNotPrime(int n) {
        assertFalse(calc.isPrime(n), n + " should NOT be prime");
    }

    @ParameterizedTest
    @DisplayName("add() with CSV inputs")
    @CsvSource({
        "1, 2, 3",
        "10, 20, 30",
        "-5, 5, 0",
        "0, 0, 0"
    })
    void testAddWithCsv(int a, int b, int expected) {
        assertEquals(expected, calc.add(a, b));
    }

    @ParameterizedTest
    @DisplayName("add() with MethodSource")
    @MethodSource("additionProvider")
    void testAddWithMethodSource(int a, int b, int expected) {
        assertEquals(expected, calc.add(a, b));
    }

    static Stream<Arguments> additionProvider() {
        return Stream.of(
            Arguments.of(1, 1, 2),
            Arguments.of(-1, 1, 0),
            Arguments.of(Integer.MAX_VALUE, 0, Integer.MAX_VALUE)
        );
    }

    // --------------------------------------------------------
    // 4. NESTED TESTS (group related tests)
    // --------------------------------------------------------
    @Nested
    @DisplayName("divide()")
    class DivideTests {
        @Test
        @DisplayName("exact division returns integer result")
        void exactDivision() {
            assertEquals(4.0, calc.divide(8, 2));
        }

        @Test
        @DisplayName("non-exact division returns double")
        void nonExactDivision() {
            assertEquals(2.5, calc.divide(5, 2), 0.0001);
        }

        @Test
        @DisplayName("negative numbers")
        void negativeNumbers() {
            assertEquals(-5.0, calc.divide(-10, 2));
        }
    }

    // --------------------------------------------------------
    // 5. ASSUMPTIONS (skip test if condition not met)
    // --------------------------------------------------------
    @Test
    @DisplayName("only runs on Linux (assumption demo)")
    void testOnlyOnLinux() {
        // assumeTrue: if condition is false, test is SKIPPED (not failed)
        assumeTrue(System.getProperty("os.name").contains("Linux"),
                   "Skipping — not on Linux");
        // This will actually run since CI/this machine is Linux
        assertTrue(true, "Running on Linux");
    }

    @Test
    @DisplayName("disabled test example")
    @Disabled("Not implemented yet")
    void skippedTest() {
        fail("This should never run");
    }
}

// =========================================================
// MOCKITO TESTS
// =========================================================
@DisplayName("BankAccount Tests (with Mockito)")
@ExtendWith(MockitoExtension.class) // Enables @Mock, @InjectMocks, etc.
class BankAccountTest {

    @Mock
    TransactionRepository mockRepo; // Mockito creates a fake implementation

    @InjectMocks
    // Creates BankAccount and injects @Mock fields into it
    // Requires a constructor that accepts the mock type
    private BankAccount account;

    @BeforeEach
    void setUp() {
        // @InjectMocks tries constructor injection, setter injection, field injection
        // Here we create manually so we can control the constructor args
        account = new BankAccount("Alice", 1000.0, mockRepo);
    }

    // --------------------------------------------------------
    // 8. BASIC MOCKING + STUBBING
    // --------------------------------------------------------
    @Test
    @DisplayName("deposit() increases balance and saves transaction")
    void testDeposit() {
        // Stubbing: configure the mock's behaviour
        // (mockRepo.save() returns void, so no stubbing needed for this)

        account.deposit(500.0);

        assertEquals(1500.0, account.getBalance());
        // Verify the mock was called exactly once with a DEPOSIT transaction
        verify(mockRepo, times(1)).save(new Transaction("DEPOSIT", 500.0));
    }

    @Test
    @DisplayName("withdraw() decreases balance and saves transaction")
    void testWithdraw() {
        account.withdraw(200.0);

        assertEquals(800.0, account.getBalance());
        verify(mockRepo).save(new Transaction("WITHDRAW", 200.0)); // times(1) is default
    }

    @Test
    @DisplayName("findAll() returns stubbed transaction list")
    void testFindAll() {
        // Stubbing: when findAll() is called, return a canned list
        List<Transaction> fakeHistory = List.of(
            new Transaction("DEPOSIT", 1000.0),
            new Transaction("WITHDRAW", 200.0)
        );
        when(mockRepo.findAll()).thenReturn(fakeHistory);

        List<Transaction> result = mockRepo.findAll();

        assertEquals(2, result.size());
        assertEquals("DEPOSIT", result.get(0).type());
    }

    // --------------------------------------------------------
    // 9. VERIFICATION
    // --------------------------------------------------------
    @Test
    @DisplayName("no transaction saved on zero/negative deposit")
    void testInvalidDeposit() {
        assertThrows(IllegalArgumentException.class, () -> account.deposit(-100));
        assertThrows(IllegalArgumentException.class, () -> account.deposit(0));

        // verify repo.save() was NEVER called
        verify(mockRepo, never()).save(any());
    }

    @Test
    @DisplayName("insufficient funds throws and no transaction saved")
    void testInsufficientFunds() {
        assertThrows(IllegalStateException.class, () -> account.withdraw(9999.0));
        verify(mockRepo, never()).save(any());
    }

    @Test
    @DisplayName("verify interaction order with InOrder")
    void testInteractionOrder() {
        account.deposit(100.0);
        account.withdraw(50.0);

        InOrder inOrder = inOrder(mockRepo);
        inOrder.verify(mockRepo).save(new Transaction("DEPOSIT", 100.0));
        inOrder.verify(mockRepo).save(new Transaction("WITHDRAW", 50.0));
    }

    // --------------------------------------------------------
    // 10. ARGUMENT CAPTORS
    // --------------------------------------------------------
    @Test
    @DisplayName("capture argument passed to save()")
    void testArgumentCaptor() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);

        account.deposit(750.0);

        // Capture the argument that was passed to save()
        verify(mockRepo).save(captor.capture());

        Transaction captured = captor.getValue();
        assertEquals("DEPOSIT", captured.type());
        assertEquals(750.0, captured.amount());
    }

    @Test
    @DisplayName("capture multiple calls")
    void testCaptorMultipleCalls() {
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);

        account.deposit(100.0);
        account.deposit(200.0);
        account.withdraw(50.0);

        verify(mockRepo, times(3)).save(captor.capture());

        List<Transaction> allCaptured = captor.getAllValues();
        assertEquals(3, allCaptured.size());
        assertEquals("DEPOSIT",  allCaptured.get(0).type());
        assertEquals("DEPOSIT",  allCaptured.get(1).type());
        assertEquals("WITHDRAW", allCaptured.get(2).type());
    }

    // --------------------------------------------------------
    // 11. SPY (wrap a REAL object, selectively stub/verify)
    // --------------------------------------------------------
    @Test
    @DisplayName("spy wraps real object — partial stubbing")
    void testSpy() {
        List<String> realList  = new ArrayList<>();
        List<String> spiedList = spy(realList);

        // Real methods work normally
        spiedList.add("A");
        spiedList.add("B");
        assertEquals(2, spiedList.size()); // real size

        // Stub only one method
        doReturn(99).when(spiedList).size(); // override size()
        assertEquals(99, spiedList.size());  // stubbed
        assertTrue(spiedList.contains("A")); // real method still works

        verify(spiedList, times(1)).contains("A");
    }

    // --------------------------------------------------------
    // 12. STUBS WITH EXCEPTIONS
    // --------------------------------------------------------
    @Test
    @DisplayName("mock throws exception on stub")
    void testMockThrows() {
        // Configure mock to throw when a method is called
        doThrow(new RuntimeException("DB connection lost"))
            .when(mockRepo).save(any(Transaction.class));

        RuntimeException ex = assertThrows(
            RuntimeException.class,
            () -> account.deposit(100.0)
        );
        assertEquals("DB connection lost", ex.getMessage());
    }
}

// =========================================================
// ENTRY POINT — just documents the topic; run via Maven/IDE
// =========================================================
public class TestingDemo {
    public static void main(String[] args) {
        System.out.println("====================================");
        System.out.println("  TESTING: JUnit 5 + Mockito");
        System.out.println("====================================");
        System.out.println();
        System.out.println("This file contains RUNNABLE TESTS, not a main() demo.");
        System.out.println("Run them with:");
        System.out.println("  mvn test -pl . -Dtest=CalculatorTest,BankAccountTest");
        System.out.println("  OR open in your IDE and run the test class directly.");
        System.out.println();
        System.out.println("""
            JUNIT 5 ANNOTATIONS SUMMARY:
              @Test                 — mark a test method
              @BeforeEach           — run before each test
              @AfterEach            — run after each test
              @BeforeAll (static)   — run once before all tests
              @AfterAll (static)    — run once after all tests
              @Disabled             — skip test
              @DisplayName          — human-readable name
              @Nested               — group tests in inner class
              @ParameterizedTest    — multiple input sets
              @ValueSource          — array of primitive/string values
              @CsvSource            — CSV rows as arguments
              @MethodSource         — static method returns Stream<Arguments>
              @Timeout              — fail if test takes too long
              @Tag                  — tag for selective test runs
              @RepeatedTest(N)      — run same test N times

            JUNIT 5 ASSERTION METHODS:
              assertEquals(expected, actual)
              assertNotEquals(expected, actual)
              assertTrue(condition)
              assertFalse(condition)
              assertNull(object)
              assertNotNull(object)
              assertSame(expected, actual)      — reference equality
              assertArrayEquals(exp, act)
              assertThrows(ExType.class, () -> ...)
              assertDoesNotThrow(() -> ...)
              assertAll(() -> ..., () -> ...)   — grouped assertions
              assertTimeout(Duration, () -> ...) — soft timeout
              assumeTrue(condition)             — skip if false

            MOCKITO CHEATSHEET:
              mock(Class)                   — create mock
              spy(object)                   — wrap real object
              when(m.call()).thenReturn(v)   — stub return value
              when(m.call()).thenThrow(ex)   — stub exception
              doReturn(v).when(spy).call()   — safe stub for spy/void
              doThrow(ex).when(mock).call()  — stub void methods
              verify(mock).method(args)      — verify called once
              verify(mock, times(N)).method  — verify called N times
              verify(mock, never()).method   — verify never called
              verify(mock, atLeast(N)).method
              verify(mock, atMost(N)).method
              verifyNoMoreInteractions(mock) — no other calls
              verifyNoInteractions(mock)     — zero calls at all
              inOrder(m1, m2)               — ordered verification
              ArgumentCaptor.forClass(T)    — capture call arguments
              any(), anyString(), eq(v)     — argument matchers
            """);
    }
}
