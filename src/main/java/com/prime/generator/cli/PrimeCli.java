package com.prime.generator.cli;

import com.prime.generator.engine.*;
import com.prime.generator.engine.exceptions.InvalidRangeException;
import com.prime.generator.engine.strategies.*;

import java.util.List;
import java.util.Locale;

public final class PrimeCli {

    private static final PrimeRunner RUNNER = new PrimeRunner(
            new PrimeGeneratorRegistry(List.of(
                    new TrialDivisionStrategy(),
                    new SimpleSieve(),
                    new BitSetSieveOdd(),
                    new SegmentSieve())));

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, java.io.PrintStream out, java.io.PrintStream err) {
        if (args.length == 0 ) {
            printUsage(err);
            return 2;
        }
        if (args[0].equals("-h") || args[0].equals("--help")) {
            printUsage(out);
            return  0;
        }

        // Parse: <strategy> <start> <end> [--list]
        boolean list = false;
        String[] pos = new String[3];
        int p = 0;
        for (String a : args) {
            if (a.equals("--list")) {
                list = true;
            }  else if (a.startsWith("--") || a.equals("-h")) {
                err.println("Unknown option: " + a);
                return 2;
            } else if (p < 3) {
                pos[p++] = a;
            } else {
                err.println("Too many arguments");
                return 2;
            }
        }
        if (p != 3) {
            err.println("Expected: <strategy> <start> <end>");
            printUsage(err);
            return 2;
        }

        PrimeStrategy strategy;
        try {
            strategy = PrimeStrategy.valueOf(pos[0].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            err.println("Unknown strategy: " + pos[0]
                    + " (valid: TRIAL_DIVISION, SIMPLE_SIEVE, SEGMENT_SIEVE)");
            return 2;
        }

        long start, end;
        try {
            start = Long.parseLong(pos[1]);
            end = Long.parseLong(pos[2]);
        } catch (NumberFormatException e) {
            err.println("start and end must be integers");
            return 2;
        }

        try {
            PrimeResult result = RUNNER.run(strategy, start, end);
            out.println("Strategy : " + result.strategy());
            out.println("Range    : [" + result.start() + ", " + result.end() + "]");
            out.println("Count    : " + result.count());
            out.println("Elapsed  : " + result.elapsed().toMillis() + " ms");

            if (list) {
                var sb = new StringBuilder(result.count() * 8);
                for (long prime : result.primes()) sb.append(prime).append('\n');
                out.print(sb);
                out.flush();
            }
            return 0;
        } catch (InvalidRangeException e) {
            err.println("Invalid range: " + e.getMessage());
            return 1;
        } catch (IllegalStateException e) {
            err.println("Error: " + e.getMessage());
            return 1;
        }
        catch (RuntimeException e) {
            err.println("Unexpected error: " + e);
            return 1;
        }
    }

    private static void printUsage(java.io.PrintStream out) {
        out.println("""
                Usage: prime-cli <strategy> <start> <end> [--list]

                  strategy   TRIAL_DIVISION | SIMPLE_SIEVE | BITSET_SIEVE | SEGMENT_SIEVE
                  start      inclusive lower bound (long)
                  end        inclusive upper bound (long)
                  --list     also print the primes 
                """);
    }
}