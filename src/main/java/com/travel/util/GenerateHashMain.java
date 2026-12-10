package com.travel.util;

/** Utility CLI to generate a PBKDF2 password hash for manual SQL account inserts. */
public class GenerateHashMain {
    public static void main(String[] args) {
        if (args.length == 0 || args[0].isBlank()) {
            System.out.println("Usage: java -cp target/classes com.travel.util.GenerateHashMain <plain-password>");
            return;
        }
        // Generate salted PBKDF2 hash without storing plaintext credentials in source files
        String hash = PasswordUtil.hashPassword(args[0]);
        System.out.println("Generated PBKDF2 Hash:");
        System.out.println(hash);
    }
}
