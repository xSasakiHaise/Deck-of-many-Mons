package com.xsasakihaise.deckofmanymons;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws IOException {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Name of this run: ");
        String runName = scanner.nextLine();
        DeckOfManyMons deck = new DeckOfManyMons(runName);
        boolean running = true;

        while(running) {
            String result = deck.drawCard();
            System.out.println("\n" + result);
            if (result.startsWith("Protect drawn")) {
                deck.handleProtection(scanner);
            }

            System.out.println("\nBe careful! The deck is dangerous, and some cards may cause you to lose everything!");
            deck.printDrawnCards();
            System.out.println("\nCurrent draw odds:");
            deck.printDrawOdds();
            if (result.startsWith("Death drawn")) {
                System.out.println("\nDeath drawn! Only protected cards remain.");
                break;
            }

            while(true) {
                System.out.print("\nDraw again? (y/n): ");
                String input = scanner.next();
                if (input.equalsIgnoreCase("y") || input.equalsIgnoreCase("n")) {
                    if (!input.equalsIgnoreCase("y")) {
                        running = false;
                    }
                    break;
                }

                System.out.println("Please enter 'y' or 'n'.");
            }
        }

        deck.endGame();
        System.out.println("\n--- Run Log (" + runName + ") ---");

        for(String logEntry : deck.getRunLog()) {
            System.out.println(logEntry);
        }

        System.out.println("\n--- End Log ---");

        for(String logEntry : deck.getEndLog()) {
            System.out.println(logEntry);
        }

        saveLogs(deck, runName);
    }

    private static void saveLogs(DeckOfManyMons deck, String runName) {
        try {
            File logDir = new File("logs");
            if (!logDir.exists()) {
                logDir.mkdir();
            }

            File logFile = new File(logDir, runName + "_runlog.txt");
            BufferedWriter writer = new BufferedWriter(new FileWriter(logFile));
            writer.write("=== RUN LOG ===\n");

            for(String line : deck.getRunLog()) {
                writer.write(line);
                writer.newLine();
            }

            writer.write("\n=== END LOG ===\n");

            for(String line : deck.getEndLog()) {
                writer.write(line);
                writer.newLine();
            }

            writer.close();
            System.out.println("Logs saved at: " + logFile.getAbsolutePath());
        } catch (IOException e) {
            e.printStackTrace();
        }

    }
}
