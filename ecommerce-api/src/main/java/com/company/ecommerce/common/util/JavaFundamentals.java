package com.company.ecommerce.common.util;

import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  JAVA FUNDAMENTALS DEEP DIVE                                      ║
 * ║  Generics, Streams, Optional, Functional Interfaces               ║
 * ║  Everything compared to JavaScript equivalents                    ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * This class exists PURELY for learning. It's never instantiated.
 * Think of it as an annotated cheat sheet that lives in the codebase.
 *
 * Run each method in a main() to see the output.
 */
@SuppressWarnings({"unused", "Convert2MethodRef"})
public final class JavaFundamentals {

    private JavaFundamentals() {}

    // ═══════════════════════════════════════════════════════════════════
    // 1. GENERICS — Java's TypeScript Generics
    // ═══════════════════════════════════════════════════════════════════

    /**
     * WHAT ARE GENERICS?
     * Write one piece of code that works with ANY type.
     * Type is checked at COMPILE TIME — no runtime ClassCastException.
     *
     * TypeScript: function identity<T>(arg: T): T { return arg; }
     * Java:       static <T> T identity(T arg) { return arg; }
     *
     * The angle brackets <T> declare a TYPE PARAMETER.
     * T is a placeholder — replaced at compile time with the actual type.
     */

    // Generic method
    static <T> List<T> repeat(T item, int times) {
        // <T> before return type = "T is a type parameter of this method"
        // T can be String, Integer, User, whatever the caller passes
        return Collections.nCopies(times, item);
        // nCopies(3, "hello") → ["hello", "hello", "hello"]
    }

    // Generic class — like ApiResponse<T> and PageResponse<T> in the codebase
    static class Box<T> {
        /*
         * TypeScript: class Box<T> { constructor(public value: T) {} }
         * Java:       class Box<T> { T value; }
         *
         * Usage:
         *   Box<String>  nameBox = new Box<>("John");
         *   Box<Integer> ageBox  = new Box<>(25);
         *
         * Without generics, you'd need: Box for String, Box for Integer...
         * OR use Object and cast manually → ClassCastException at runtime.
         * Generics = safety + reuse.
         */
        private final T value;

        Box(T value) { this.value = value; }
        T getValue()  { return value; }

        // Generic method WITHIN a generic class (T is the class's T)
        <R> Box<R> map(Function<T, R> mapper) {
            /*
             * Like Array.map() but for a Box.
             * TypeScript: map<R>(fn: (val: T) => R): Box<R>
             *
             * Usage:
             *   Box<String> nameBox = new Box<>("john doe");
             *   Box<Integer> lengthBox = nameBox.map(String::length);
             *   // lengthBox.getValue() → 8
             *
             * This is how Optional.map() works internally!
             */
            return new Box<>(mapper.apply(this.value));
        }
    }

    // Bounded generics — constrain what types T can be
    static <T extends Comparable<T>> T findMax(List<T> list) {
        /*
         * "T extends Comparable<T>" = T must implement Comparable.
         * This allows calling compareTo() on T values.
         *
         * Valid: findMax(List<Integer>), findMax(List<String>)
         * INVALID: findMax(List<User>) — User doesn't implement Comparable
         *          → COMPILE ERROR (caught before runtime!)
         *
         * TypeScript: <T extends { compareTo: (other: T) => number }>
         */
        if (list.isEmpty()) throw new NoSuchElementException("List is empty");
        T max = list.get(0);
        for (T item : list) {
            if (item.compareTo(max) > 0) max = item;
        }
        return max;
    }

    // ═══════════════════════════════════════════════════════════════════
    // 2. STREAMS API — Java's Array Methods on Steroids
    // ═══════════════════════════════════════════════════════════════════

    static void streamsDemo() {
        List<String> names = List.of("Alice", "Bob", "Charlie", "Dave", "Eve");

        // ── filter ────────────────────────────────────────────────────
        List<String> longNames = names.stream()
            .filter(name -> name.length() > 3)
            .toList();
        // JS: names.filter(name => name.length > 3)
        // Result: ["Alice", "Charlie", "Dave"]

        // ── map ───────────────────────────────────────────────────────
        List<Integer> nameLengths = names.stream()
            .map(String::length)     // method reference = name -> name.length()
            .toList();
        // JS: names.map(name => name.length)
        // Result: [5, 3, 7, 4, 3]

        // ── filter + map (chained) ────────────────────────────────────
        List<String> upperLong = names.stream()
            .filter(n -> n.length() > 3)
            .map(String::toUpperCase)
            .toList();
        // JS: names.filter(n => n.length > 3).map(n => n.toUpperCase())
        // Result: ["ALICE", "CHARLIE", "DAVE"]

        // ── reduce ────────────────────────────────────────────────────
        int totalLength = names.stream()
            .mapToInt(String::length)
            .sum();
        // JS: names.reduce((sum, n) => sum + n.length, 0)
        // Result: 22

        // ── collect to different structures ───────────────────────────
        Map<Integer, List<String>> byLength = names.stream()
            .collect(Collectors.groupingBy(String::length));
        // JS: names.reduce((acc, n) => { (acc[n.length] ??= []).push(n); return acc; }, {})
        // Result: { 3: ["Bob", "Eve"], 4: ["Dave"], 5: ["Alice"], 7: ["Charlie"] }

        String joined = names.stream()
            .collect(Collectors.joining(", ", "[", "]"));
        // JS: '[' + names.join(', ') + ']'
        // Result: "[Alice, Bob, Charlie, Dave, Eve]"

        Map<Boolean, List<String>> partitioned = names.stream()
            .collect(Collectors.partitioningBy(n -> n.length() > 3));
        // partitioningBy = split into two groups: true and false
        // JS: { true: names.filter(n=>n.length>3), false: names.filter(n=>n.length<=3) }

        // ── sorted ────────────────────────────────────────────────────
        List<String> sorted = names.stream()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .toList();
        // JS: [...names].sort((a, b) => b.length - a.length)
        // Result: ["Charlie", "Alice", "Dave", "Bob", "Eve"]

        // ── findFirst ─────────────────────────────────────────────────
        Optional<String> first = names.stream()
            .filter(n -> n.startsWith("C"))
            .findFirst();
        // JS: names.find(n => n.startsWith('C'))
        // Returns Optional<String> — not null — forces you to handle "not found"

        // ── anyMatch / allMatch / noneMatch ───────────────────────────
        boolean anyLong  = names.stream().anyMatch(n -> n.length() > 5);  // JS: some()
        boolean allShort = names.stream().allMatch(n -> n.length() < 10); // JS: every()
        boolean noneNum  = names.stream().noneMatch(n -> n.matches("\\d+"));

        // ── flatMap — flattening nested collections ────────────────────
        List<List<String>> nested = List.of(
            List.of("a", "b"),
            List.of("c", "d"),
            List.of("e")
        );
        List<String> flat = nested.stream()
            .flatMap(Collection::stream)  // flatten each inner list
            .toList();
        // JS: nested.flat() or nested.flatMap(x => x)
        // Result: ["a", "b", "c", "d", "e"]

        // ── REAL-WORLD example: transform page of User entities ────────
        // userRepository.findAll(pageable)
        //   .stream()
        //   .filter(User::isActive)
        //   .map(userMapper::toResponse)
        //   .collect(Collectors.toList())
        // This is exactly what you do in service layers.
    }

    // ═══════════════════════════════════════════════════════════════════
    // 3. OPTIONAL — The Null-Safe Container
    // ═══════════════════════════════════════════════════════════════════

    static void optionalDemo() {
        /*
         * Optional<T> = a box that either contains a value OR is empty.
         * It forces you to handle the "not found" case explicitly.
         * Eliminates NullPointerException — Java's #1 runtime error.
         *
         * MERN equivalent:
         *   undefined/null checks + optional chaining in JS:
         *   const name = user?.profile?.name ?? 'Anonymous';
         *
         *   Java Optional is more structured — it's a TYPE, not a language feature.
         */

        // Creating Optional
        Optional<String> present = Optional.of("hello");           // has value — never null inside
        Optional<String> empty   = Optional.empty();               // empty — like null but explicit
        Optional<String> maybe   = Optional.ofNullable(null);      // might be null — safe

        // ── Pattern 1: orElse (provide default) ───────────────────────
        String value = maybe.orElse("default");
        // JS: maybe ?? 'default'

        // ── Pattern 2: orElseGet (lazy default — computed only if needed) ──
        String computed = maybe.orElseGet(() -> "computed-" + System.currentTimeMillis());
        // JS: maybe ?? (() => 'computed-' + Date.now())()
        // Use orElseGet when the default is expensive to compute (DB call, etc.)

        // ── Pattern 3: orElseThrow ────────────────────────────────────
        String result = present.orElseThrow(() ->
            new NoSuchElementException("Value not found"));
        // JS: value ?? (() => { throw new Error('Not found') })()
        // This is exactly what userRepository.findById().orElseThrow() does!

        // ── Pattern 4: map — transform if present ─────────────────────
        Optional<Integer> length = present.map(String::length);
        // JS: present?.length (optional chaining)
        // If present: runs String::length → Optional.of(5)
        // If empty:   does nothing → Optional.empty()

        // ── Pattern 5: flatMap — avoid Optional<Optional<T>> ──────────
        Optional<String> username = Optional.of("john@example.com")
            .flatMap(email -> Optional.ofNullable(email.split("@")[0]));
        // When map returns Optional<T>, you get Optional<Optional<T>>.
        // flatMap "flattens" it to Optional<T>.
        // JS: same as flatMap in arrays — prevents nesting.

        // ── Pattern 6: filter ─────────────────────────────────────────
        Optional<String> valid = present.filter(s -> s.length() > 3);
        // If filter condition false → Optional.empty()
        // JS: value && value.length > 3 ? value : null

        // ── Pattern 7: ifPresent (side effect) ────────────────────────
        present.ifPresent(v -> System.out.println("Found: " + v));
        // JS: if (present) { console.log('Found:', present) }

        // ── REAL-WORLD: Repository + Optional ─────────────────────────
        // userRepository.findByEmail(email)                 // Optional<User>
        //   .map(userMapper::toResponse)                    // Optional<UserResponse>
        //   .orElseThrow(() -> new UserNotFoundException()) // throws if empty
        // This is the standard pattern in every service method.
    }

    // ═══════════════════════════════════════════════════════════════════
    // 4. FUNCTIONAL INTERFACES — Java's Function Types
    // ═══════════════════════════════════════════════════════════════════

    static void functionalInterfacesDemo() {
        /*
         * Java's 4 core functional interfaces (in java.util.function):
         *
         * Supplier<T>        = () -> T          "gives you something"
         * Consumer<T>        = T -> void        "does something with T, no return"
         * Function<T, R>     = T -> R           "transforms T to R"
         * Predicate<T>       = T -> boolean     "tests T, returns true/false"
         *
         * JS equivalents: just... regular functions. Java needs NAMED types for them.
         * TypeScript: () => T, (x: T) => void, (x: T) => R, (x: T) => boolean
         */

        Supplier<String>          greet   = () -> "Hello, World!";
        Consumer<String>          print   = msg -> System.out.println(msg);
        Function<String, Integer> length  = str -> str.length();
        Predicate<String>         isLong  = str -> str.length() > 5;

        // Usage:
        String msg    = greet.get();          // "Hello, World!"
        print.accept(msg);                    // prints it
        int len       = length.apply(msg);    // 13
        boolean long_ = isLong.test(msg);     // true

        // Composing functions (like function composition in FP):
        Function<String, String> trimAndUpper =
            ((Function<String, String>) String::trim)
                .andThen(String::toUpperCase);
        // JS: const trimAndUpper = str => str.trim().toUpperCase();

        // BiFunction: takes TWO inputs
        BiFunction<String, Integer, String> repeat = (str, n) -> str.repeat(n);
        // JS: const repeat = (str, n) => str.repeat(n);
    }

    // ═══════════════════════════════════════════════════════════════════
    // 5. METHOD REFERENCES — Shorthand for Lambdas
    // ═══════════════════════════════════════════════════════════════════

    static void methodReferencesDemo() {
        /*
         * Method references are shorthand for lambdas that just call a method.
         *
         * FOUR TYPES:
         *
         * 1. Static method:
         *    Lambda:    n -> Integer.parseInt(n)
         *    Reference: Integer::parseInt
         *    JS:        parseInt (function reference)
         *
         * 2. Instance method on a specific object:
         *    Lambda:    s -> myString.startsWith(s)
         *    Reference: myString::startsWith
         *    JS:        myString.startsWith.bind(myString)
         *
         * 3. Instance method on an unknown object (most common):
         *    Lambda:    str -> str.length()
         *    Reference: String::length
         *    JS:        str => str.length  (can't really shorthand in JS)
         *
         * 4. Constructor:
         *    Lambda:    () -> new ArrayList<>()
         *    Reference: ArrayList::new
         *    JS:        () => new Array()
         */

        // Examples from the codebase:
        // .map(userMapper::toResponse)     = user -> userMapper.toResponse(user)  (type 2)
        // .map(String::toUpperCase)         = str -> str.toUpperCase()             (type 3)
        // .collect(Collectors.toList())
        // userRepository.findAll().stream().map(User::getEmail)  (type 3)
        // BigDecimal::add  = (a, b) -> a.add(b)                  (type 3)
    }

    // ═══════════════════════════════════════════════════════════════════
    // MAIN — run all demos
    // ═══════════════════════════════════════════════════════════════════

    public static void main(String[] args) {
        System.out.println("=== GENERICS DEMO ===");
        System.out.println(repeat("Java", 3));

        Box<String> box = new Box<>("hello");
        Box<Integer> lengthBox = box.map(String::length);
        System.out.println("Box value: " + box.getValue());
        System.out.println("Box mapped: " + lengthBox.getValue());

        System.out.println("Max: " + findMax(List.of(3, 1, 4, 1, 5, 9, 2, 6)));

        System.out.println("\n=== STREAMS DEMO ===");
        streamsDemo();

        System.out.println("\n=== OPTIONAL DEMO ===");
        optionalDemo();

        System.out.println("\n=== FUNCTIONAL INTERFACES DEMO ===");
        functionalInterfacesDemo();

        System.out.println("\nAll demos complete.");
    }
}
