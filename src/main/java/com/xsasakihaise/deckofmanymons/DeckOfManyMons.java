package com.xsasakihaise.deckofmanymons;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;

public class DeckOfManyMons {
    private static final String RESET = "\u001b[0m";
    private static final String YELLOW = "\u001b[33m";
    private static final String CYAN = "\u001b[36m";
    private static final String GREEN = "\u001b[32m";
    private static final String LIME = "\u001b[92m";
    private final Map<String, Integer> cardTypeAmounts = new HashMap();
    private final Map<String, String> cardTypeTags = new HashMap();
    private final List<String> drawnCards = new ArrayList();
    private final Set<Integer> protectedIndices = new HashSet();
    private final List<String> runLog = new ArrayList();
    private final List<String> endLog = new ArrayList();
    private final Set<String> specialTypes = new HashSet(Arrays.asList("protect", "death", "retry"));
    private final Random random = new Random();
    private final String runName;
    private boolean retryProtected = false;
    private boolean ended = false;

    public DeckOfManyMons(String runName) throws IOException {
        this.runName = runName;
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("data/card_types.json");
        if (is == null) {
            throw new IOException("card_types.json not found in resources!");
        } else {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(is);
            Iterator<String> it = root.fieldNames();

            while(it.hasNext()) {
                String key = (String)it.next();
                JsonNode n = root.get(key);
                int amount = n.get("amount").asInt();
                String tag = n.get("tag").asText();
                this.cardTypeAmounts.put(key, amount);
                this.cardTypeTags.put(key, tag);
            }

            this.runLog.add("Run started: " + runName);
        }
    }

    public String drawCard() throws IOException {
        if (this.ended) {
            return "The game has already ended.";
        } else {
            List<String> weighted = new ArrayList();

            for(Map.Entry<String, Integer> e : this.cardTypeAmounts.entrySet()) {
                for(int i = 0; i < (Integer)e.getValue(); ++i) {
                    weighted.add(e.getKey());
                }
            }

            String drawnType = (String)weighted.get(this.random.nextInt(weighted.size()));
            String result;
            if (this.specialTypes.contains(drawnType)) {
                if ("protect".equals(drawnType)) {
                    result = (String)this.cardTypeTags.get("protect") + " drawn! Choose a previously drawn card to protect.";
                    this.drawnCards.add("protect");
                    this.runLog.add(result);
                } else if ("death".equals(drawnType)) {
                    result = (String)this.cardTypeTags.get("death") + " drawn! All cards except protected and retry are lost.";
                    this.drawnCards.add("death");
                    this.runLog.add(result);
                    this.handleDeath();
                } else {
                    result = (String)this.cardTypeTags.get("retry") + " drawn! This card is automatically protected.";
                    this.drawnCards.add("retry");
                    this.protectedIndices.add(this.drawnCards.size() - 1);
                    this.retryProtected = true;
                    this.runLog.add(result);
                }
            } else {
                String fileName = "data/tables/" + drawnType + ".json";
                InputStream is = this.getClass().getClassLoader().getResourceAsStream(fileName);
                if (is == null) {
                    result = "No file found for type: " + drawnType;
                } else {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode monsNode = mapper.readTree(is);
                    List<String> names = new ArrayList();
                    monsNode.fieldNames().forEachRemaining(names::add);
                    if (names.isEmpty()) {
                        result = "No cards found for type: " + drawnType;
                    } else {
                        String drawnMon = (String)names.get(this.random.nextInt(names.size()));
                        boolean shiny = this.random.nextInt(10) == 0;
                        String rawCard = drawnType + " - " + drawnMon + (shiny ? " (Shiny)" : "");
                        this.drawnCards.add(rawCard);
                        result = "Drawn: " + (String)this.cardTypeTags.get(drawnType) + " - " + drawnMon + (shiny ? " (Shiny)" : "");
                    }
                }

                this.runLog.add(result);
            }

            return result;
        }
    }

    public void protectCard(int index) {
        if (index >= 0 && index < this.drawnCards.size() && !this.protectedIndices.contains(index)) {
            this.protectedIndices.add(index);
            this.runLog.add("Card protected: " + (String)this.drawnCards.get(index));
        }

    }

    private void handleDeath() {
        List<String> kept = new ArrayList();
        Set<Integer> newProtected = new HashSet();
        int newIdx = 0;

        for(int i = 0; i < this.drawnCards.size(); ++i) {
            String c = (String)this.drawnCards.get(i);
            if (this.protectedIndices.contains(i) || "retry".equals(c)) {
                kept.add(c);
                if (this.protectedIndices.contains(i)) {
                    newProtected.add(newIdx);
                }

                ++newIdx;
            }
        }

        this.drawnCards.clear();
        this.drawnCards.addAll(kept);
        this.protectedIndices.clear();
        this.protectedIndices.addAll(newProtected);
    }

    public void endGame() {
        this.ended = true;
        if (this.drawnCards.contains("death")) {
            this.endLog.add("Game ended after Death. Protected cards:");

            for(int i = 0; i < this.drawnCards.size(); ++i) {
                String card = (String)this.drawnCards.get(i);
                if (this.protectedIndices.contains(i) || "retry".equals(card)) {
                    String mark = "retry".equals(card) ? " [protected]" : "";
                    this.endLog.add(card + mark);
                }
            }
        } else {
            this.endLog.add("Game ended. All drawn cards:");

            for(int i = 0; i < this.drawnCards.size(); ++i) {
                String card = (String)this.drawnCards.get(i);
                String mark = !this.protectedIndices.contains(i) && !"retry".equals(card) ? "" : " [protected]";
                this.endLog.add(card + mark);
            }
        }

    }

    public void printDrawOdds() {
        List<String> order = Arrays.asList("pokemon", "hellasian", "ultra_beast", "paradox", "mythical", "legendary", "death", "protect", "retry");
        Map<String, Integer> remainingCounts = new LinkedHashMap();
        int totalRemaining = 0;

        for(String type : order) {
            Integer amountObj = (Integer)this.cardTypeAmounts.get(type);
            if (amountObj != null) {
                int amount = amountObj;
                int drawnCount = 0;

                for(String card : this.drawnCards) {
                    String cardType = card.contains(" - ") ? card.split(" - ")[0] : card;
                    if (cardType.equals(type)) {
                        ++drawnCount;
                    }
                }

                int remaining = amount - drawnCount;
                if (remaining > 0) {
                    remainingCounts.put(type, remaining);
                    totalRemaining += remaining;
                }
            }
        }

        for(Map.Entry<String, Integer> e : remainingCounts.entrySet()) {
            String type = (String)e.getKey();
            int remaining = (Integer)e.getValue();
            double percent = totalRemaining == 0 ? (double)0.0F : (double)remaining * (double)100.0F / (double)totalRemaining;
            int barLength = 20;
            int filled = (int)((double)barLength * percent / (double)100.0F);
            String bar = "\u001b[92m" + repeatChar('#', filled) + "\u001b[0m" + repeatChar('-', barLength - filled);
            String label = this.cardTypeTags.containsKey(type) ? (String)this.cardTypeTags.get(type) : type;
            System.out.printf("%-12s: %6.2f%% %s\n", label, percent, bar);
        }

    }

    public void printDrawnCards() {
        System.out.println("Drawn cards so far:");

        for(int i = 0; i < this.drawnCards.size(); ++i) {
            String card = (String)this.drawnCards.get(i);
            boolean shiny = card.contains("(Shiny)");
            boolean prot = this.protectedIndices.contains(i);
            String color = "\u001b[0m";
            if (shiny && prot) {
                color = "\u001b[32m";
            } else if (shiny) {
                color = "\u001b[33m";
            } else if (prot) {
                color = "\u001b[36m";
            }

            String display = card;

            for(String type : this.cardTypeTags.keySet()) {
                if (display.startsWith(type + " -")) {
                    display = display.replaceFirst(type, (String)this.cardTypeTags.get(type));
                    break;
                }

                if (display.equals(type)) {
                    display = (String)this.cardTypeTags.get(type);
                    break;
                }
            }

            if (prot && !"retry".equals(card)) {
                display = display + " [protected]";
            }

            System.out.println(i + ": " + color + display + "\u001b[0m");
        }

    }

    public void handleProtection(Scanner scanner) {
        System.out.println("\nPreviously drawn cards:");

        for(int i = 0; i < this.drawnCards.size() - 1; ++i) {
            String card = (String)this.drawnCards.get(i);
            String mark = !this.protectedIndices.contains(i) && !card.equals("retry") ? "" : " [protected]";
            System.out.println(i + ": " + card + mark);
        }

        int idx = -1;

        while(true) {
            System.out.print("Enter index of card to protect: ");
            String input = scanner.next();

            try {
                idx = Integer.parseInt(input);
                if (idx >= 0 && idx < this.drawnCards.size() - 1) {
                    if (!this.protectedIndices.contains(idx) && !((String)this.drawnCards.get(idx)).equals("retry")) {
                        break;
                    }

                    System.out.println("Card is already protected.");
                } else {
                    System.out.println("Invalid index.");
                }
            } catch (NumberFormatException var5) {
                System.out.println("Please enter a number.");
            }
        }

        this.protectCard(idx);
    }

    private static String repeatChar(char c, int n) {
        StringBuilder sb = new StringBuilder(n <= 0 ? 0 : n);

        for(int i = 0; i < n; ++i) {
            sb.append(c);
        }

        return sb.toString();
    }

    public List<String> getDrawnCards() {
        return new ArrayList(this.drawnCards);
    }

    public Set<Integer> getProtectedIndices() {
        return new HashSet(this.protectedIndices);
    }

    public List<String> getRunLog() {
        return new ArrayList(this.runLog);
    }

    public List<String> getEndLog() {
        return new ArrayList(this.endLog);
    }
}
