/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.example.chatapp;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.JOptionPane;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 *
 * @author hifi
 */
public class Message {

    public enum Status { SENT, DISREGARDED, STORED }

    private String messageId;       // 10-digit string
    private int messageNumber;      // 0-based index of the message
    private String recipient;       // recipient phone string
    private String messageText;     // message content
    private String messageHash;     // auto-generated
    private Status status;

    // === NEW STATIC ARRAYS FOR MESSAGE STORAGE (Requirement 1) ===
    public static List<Message> sentMessages = new ArrayList<>();
    public static List<Message> disregardedMessages = new ArrayList<>();
    public static List<Message> storedMessages = new ArrayList<>();
    public static List<String> messageHashes = new ArrayList<>();
    public static List<String> messageIDs = new ArrayList<>();
    // =============================================================

    // Constructor used by runtime (generates random messageId)
    public Message(int messageNumber, String recipient, String messageText) {
        this.messageNumber = messageNumber;
        this.recipient = recipient;
        this.messageText = messageText;
        this.messageId = generateMessageId();
        this.messageHash = createMessageHash();
        this.status = null;
    }

    // Constructor used in tests where we want a deterministic messageId
    // Modified to include messageId in constructor for Test Data 4 (no recipient/text)
    public Message(String messageId, int messageNumber, String recipient, String messageText) {
        this.messageNumber = messageNumber;
        this.recipient = recipient;
        this.messageText = messageText;
        this.messageId = messageId;
        this.messageHash = createMessageHash();
        this.status = null;
    }

    // Generate a 10-digit message ID (leading zeros allowed)
    public static String generateMessageId() {
        Random rnd = new Random();
        long v = Math.abs(rnd.nextLong()) % 1_000_000_0000L; // up to 10 digits
        return String.format("%010d", v);
    }

    // Method: checkMessageID - ensures it's exactly 10 digits
    public boolean checkMessageID() {
        return this.messageId != null && this.messageId.matches("\\d{10}");
    }

    // Method: checkRecipientCell - we reuse the SA international format: +27 followed by 9 digits
    // (This mirrors the Login.checkCellphone regex used in registration.)
    public boolean checkRecipientCell() {
        if (this.recipient == null) return false;
        return this.recipient.matches("^\\+27\\d{9}$");
    }

    // Method: createMessageHash - first two digits of messageId : messageNumber : first+last words (upper case, punctuation removed)
    public String createMessageHash() {
        String firstTwo = this.messageId != null && this.messageId.length() >= 2 ? this.messageId.substring(0,2) : "00";
        String combined = "";
        if (this.messageText != null && !this.messageText.trim().isEmpty()) {
            String[] parts = this.messageText.trim().split("\\s+");
            String first = parts.length > 0 ? parts[0].replaceAll("[^A-Za-z0-9]", "") : "";
            String last = parts.length > 0 ? parts[parts.length - 1].replaceAll("[^A-Za-z0-9]", "") : "";
            combined = (first + last).toUpperCase();
        }
        return String.format("%s:%d:%s", firstTwo, this.messageNumber, combined);
    }

    // Method: validateMessageLength (static helper)
    // returns success message or error message with how many chars exceed the 250 limit
    public static String validateMessageLength(String text) {
        if (text == null) text = "";
        int len = text.length();
        if (len <= 250) return "Message ready to send.";
        int excess = len - 250;
        return String.format("Message exceeds 250 characters by %d, please reduce size.", excess);
    }

    // Method: performAction(int) - non-GUI action that is testable (0 send, 1 disregard, 2 store)
    public String performAction(int actionCode) {
        switch (actionCode) {
            case 0:
                this.status = Status.SENT;
                // === Update Arrays on Action ===
                sentMessages.add(this);
                messageHashes.add(this.messageHash);
                messageIDs.add(this.messageId);
                // ==============================
                return "Message successfully sent";
            case 1:
                this.status = Status.DISREGARDED;
                // === Update Arrays on Action ===
                disregardedMessages.add(this);
                // ==============================
                return "Press 0 to delete message.";
            case 2:
                this.status = Status.STORED;
                // === Update Arrays on Action ===
                storedMessages.add(this);
                // ==============================
                return "Message successfully stored.";
            default:
                this.status = Status.DISREGARDED;
                return "Action cancelled, message disregarded.";
        }
    }

    // Method: sendMessageViaDialog - GUI option dialog for runtime
    public String sendMessageViaDialog() {
        Object[] options = {"Send message", "Disregard Message", "Store Message to send later"};
        int choice = JOptionPane.showOptionDialog(null,
                "Choose what to do with the message:",
                "Message options",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]);
        return performAction(choice);
    }

    // Method: printMessageDetails - returns full details in the requested order
    public String printMessageDetails() {
        return String.format("MessageID: %s\nMessage Hash: %s\nRecipient: %s\nMessage: %s",
                this.messageId, this.messageHash, this.recipient, this.messageText);
    }

    // Method: returnTotalMessages - returns count of messages whose status == SENT
    public static int returnTotalMessages(List<Message> list) {
        if (list == null) return 0;
        int count = 0;
        for (Message m : list) if (m.status == Status.SENT) count++;
        return count;
    }

    // Method: printMessages - returns a concatenated string of all messages (for display)
    public static String printMessages(List<Message> list) {
        if (list == null || list.isEmpty()) return "No messages.";
        StringBuilder sb = new StringBuilder();
        for (Message m : list) {
            sb.append(m.printMessageDetails());
            sb.append("\n-----------------\n");
        }
        return sb.toString();
    }

    // Method: storeMessagesToJson - writes messages to a file as a JSON array (simple dependency-free writer)
    public static void storeMessagesToJson(List<Message> list, String filepath) throws IOException {
        if (list == null) list = java.util.Collections.emptyList();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < list.size(); i++) {
            Message m = list.get(i);
            sb.append("  {\n");
            // The JSON writer MUST use the existing status from the Message object
            String currentStatusName = m.status == null ? "UNKNOWN" : m.status.name();
            
            sb.append("    \"messageId\": \"").append(m.messageId).append("\",\n");
            sb.append("    \"messageNumber\": ").append(m.messageNumber).append(",\n");
            sb.append("    \"recipient\": \"").append(escapeJson(m.recipient)).append("\",\n");
            sb.append("    \"messageText\": \"").append(escapeJson(m.messageText)).append("\",\n");
            sb.append("    \"messageHash\": \"").append(escapeJson(m.messageHash)).append("\",\n");
            sb.append("    \"status\": \"").append(currentStatusName).append("\"\n");
            sb.append("  }");
            if (i < list.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");
        try (FileWriter fw = new FileWriter(filepath, false)) {
            fw.write(sb.toString());
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
    
    // === NEW STATIC METHOD: JSON Reader (Requirement 1 - Stored Messages) ===
    /**
     * Reads messages from the specified JSON file and populates the storedMessages array.
     * Note: This is a simplified JSON parser based on the structure created by storeMessagesToJson.
     */
    public static void loadStoredMessages(String filepath) {
        File f = new File(filepath);
        if (!f.exists()) return; // No file to load

        try {
            String content = new String(Files.readAllBytes(Paths.get(filepath)));
            
            // Regex to find message blocks in the JSON array structure
            // Simplified regex assuming no nested braces in messageText
            Pattern messagePattern = Pattern.compile("\\{\\s*\"messageId\":\\s*\"([^\"]*)\",\\s*\"messageNumber\":\\s*(\\d+),\\s*\"recipient\":\\s*\"([^\"]*)\",\\s*\"messageText\":\\s*\"([^\"]*)\",\\s*\"messageHash\":\\s*\"([^\"]*)\",\\s*\"status\":\\s*\"([^\"]*)\"\\s*\\}");
            Matcher matcher = messagePattern.matcher(content);
            
            // Clear current list to prevent duplicates on multiple loads
            storedMessages.clear(); 
            
            while (matcher.find()) {
                String id = matcher.group(1);
                int number = Integer.parseInt(matcher.group(2));
                String recipient = matcher.group(3);
                String text = unescapeJson(matcher.group(4));
                String hash = matcher.group(5);
                String statusStr = matcher.group(6);
                
                // Create a Message object (using the deterministic constructor)
                Message loadedMsg = new Message(id, number, recipient, text);
                loadedMsg.messageHash = hash; // Override hash just in case
                try {
                    loadedMsg.status = Status.valueOf(statusStr);
                } catch (IllegalArgumentException e) {
                    loadedMsg.status = null; // UNKNOWN if parsing fails
                }
                
                // Only add messages that are actually STORED according to the file
                if (loadedMsg.status == Status.STORED) {
                     storedMessages.add(loadedMsg);
                }
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Error loading stored messages: " + e.getMessage());
        } catch (NumberFormatException e) {
             JOptionPane.showMessageDialog(null, "Error parsing message number in JSON: " + e.getMessage());
        }
    }
    
    // Helper to reverse escapeJson
    private static String unescapeJson(String s) {
        if (s == null) return "";
        // Reverse order of escape: \\n -> \n, \\" -> ", then \\\\ -> \
        return s.replace("\\n", "\n").replace("\\r", "\r").replace("\\\"", "\"").replace("\\\\", "\\");
    }
    // ========================================================================
    
    
    // === NEW STATIC METHOD: Delete Message by Hash (Requirement 2.e) ===
    /**
     * Deletes a message from all relevant lists using its message hash.
     * Returns the deleted message text or null if not found.
     */
    public static String deleteMessageByHash(String hash) {
        // Search in Sent Messages
        for (int i = 0; i < sentMessages.size(); i++) {
            if (sentMessages.get(i).getMessageHash().equals(hash)) {
                Message m = sentMessages.remove(i);
                messageHashes.remove(hash); // Remove from hash list
                messageIDs.remove(m.messageId); // Remove from ID list
                return m.getMessageText();
            }
        }
        // Search in Disregarded Messages
        for (int i = 0; i < disregardedMessages.size(); i++) {
            if (disregardedMessages.get(i).getMessageHash().equals(hash)) {
                return disregardedMessages.remove(i).getMessageText();
            }
        }
        // Search in Stored Messages (and remove from JSON file)
        for (int i = 0; i < storedMessages.size(); i++) {
            if (storedMessages.get(i).getMessageHash().equals(hash)) {
                Message m = storedMessages.remove(i);
                // Re-save the remaining stored messages to the JSON file
                try {
                     // Path is hardcoded here to match where it's saved in ChatAppGUI
                    String filepath = System.getProperty("user.home") + "/stored_messages.json";
                    Message.storeMessagesToJson(storedMessages, filepath);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(null, "Warning: Could not update messages file after deletion: " + ex.getMessage());
                }
                return m.getMessageText();
            }
        }
        return null;
    }
    // ==================================================================
    
    // === NEW STATIC METHOD: Search Messages by Recipient (Requirement 2.d) ===
    /**
     * Searches sent and stored messages for a specific recipient.
     */
    public static String searchMessagesByRecipient(String recipient) {
        StringBuilder sb = new StringBuilder();
        int count = 0;
        
        // Search Sent Messages
        for (Message m : sentMessages) {
            if (m.getRecipient().equals(recipient)) {
                sb.append("SENT: \"").append(m.getMessageText()).append("\"\n");
                count++;
            }
        }
        
        // Search Stored Messages
        for (Message m : storedMessages) {
            if (m.getRecipient().equals(recipient)) {
                sb.append("STORED: \"").append(m.getMessageText()).append("\"\n");
                count++;
            }
        }

        if (count == 0) {
            return "No sent or stored messages found for recipient: " + recipient;
        }
        return "Messages for " + recipient + ":\n" + sb.toString();
    }
    // =========================================================================
    
    // === NEW STATIC METHOD: Find Longest Message (Requirement 2.b) ===
    public static Message findLongestSentMessage() {
        Message longest = null;
        int maxLength = -1;
        for (Message m : sentMessages) {
            if (m.getMessageText() != null && m.getMessageText().length() > maxLength) {
                maxLength = m.getMessageText().length();
                longest = m;
            }
        }
        return longest;
    }
    // ================================================================

    // Getters for tests (No changes required, but listed for context)
    public String getMessageId() { return messageId; }
    public int getMessageNumber() { return messageNumber; }
    public String getRecipient() { return recipient; }
    public String getMessageText() { return messageText; }
    public String getMessageHash() { return messageHash; }
    public Status getStatus() { return status; }
}