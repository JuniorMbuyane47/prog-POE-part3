/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.example.chatapp;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.IOException;


/**
 *
 * @author hifi
 */
public class ChatAppGUI {
    
    // === HELPER METHOD FOR PRE-POPULATING TEST DATA (Required for unit testing setup) ===
    private static void populateTestData(String loggedUsername) {
        // Clear any existing data
        Message.sentMessages.clear();
        Message.disregardedMessages.clear();
        Message.storedMessages.clear();
        Message.messageHashes.clear();
        Message.messageIDs.clear();
        
        // Test Data Message 1: Sent
        Message m1 = new Message("1111111111", 0, "+27834557896", "Did you get the cake?");
        m1.performAction(0); // Set status to SENT and populate arrays

        // Test Data Message 2: Stored
        Message m2 = new Message("2222222222", 1, "+27838884567", "Where are you? You are late! I have asked you to be on time.");
        m2.performAction(2); // Set status to STORED and populate arrays

        // Test Data Message 3: Disregarded
        Message m3 = new Message("3333333333", 2, "+27834484567", "Yohoooo, I am at your gate.");
        m3.performAction(1); // Set status to DISREGARDED and populate arrays
        
        // Test Data Message 4: Sent (Developer is implicitly the sender, but the data only specifies a recipient/developer number)
        // Note: The Message class doesn't store the sender, only the recipient. 
        // We use the 'Developer' number (0838884567) as the message ID for search testing.
        // We will manually set the message ID for testing the search by ID requirement.
        Message m4 = new Message("0838884567", 3, "+27123456789", "It is dinner time !");
        m4.performAction(0); // Set status to SENT and populate arrays
        
        // Test Data Message 5: Stored
        Message m5 = new Message("5555555555", 4, "+27838884567", "Ok, I am leaving without you.");
        m5.performAction(2); // Set status to STORED and populate arrays
        
        // Save the stored messages to the file so the JSON load feature can be tested
        try {
            Message.storeMessagesToJson(Message.storedMessages, System.getProperty("user.home") + "/stored_messages.json");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "Failed to save initial test data for stored messages: " + ex.getMessage());
        }
        
        JOptionPane.showMessageDialog(null, "Test data (5 messages) pre-loaded for demonstration/testing.");
    }
    // =============================================================================================

    public static void main(String[] args) {
        // === UI STYLE SETTINGS ===
        UIManager.put("OptionPane.background", new Color(128, 0, 128)); // purple
        UIManager.put("Panel.background", new Color(128, 0, 128));      // purple
        UIManager.put("OptionPane.messageForeground", Color.BLACK);     // black text
        UIManager.put("OptionPane.border", new LineBorder(Color.BLUE, 4)); // blue border
        UIManager.put("Button.background", Color.WHITE);
        UIManager.put("Button.foreground", Color.BLACK);

        login login = new login();

        // === SINGLE POPUP SCREEN WITH LOGO AND WELCOME MESSAGE ===
        ImageIcon logoIcon = new ImageIcon("logo.png"); // ensure logo.png is in same folder as your .java file
        JLabel logoLabel = new JLabel("<html><center><h1 style='color:black;'>KMQuickChat</h1>"
                + "<p style='color:black;'>“Connect. Chat. Create Moments.”</p></center></html>", logoIcon, JLabel.CENTER);
        logoLabel.setHorizontalTextPosition(JLabel.CENTER);
        logoLabel.setVerticalTextPosition(JLabel.BOTTOM);
        JOptionPane.showMessageDialog(null, logoLabel, "Welcome to KMQuickChat", JOptionPane.PLAIN_MESSAGE);

        // === REGISTRATION PHASE (No changes required) ===
        while (true) {
            JOptionPane.showMessageDialog(null, "Let's get you started! Please complete your registration.");

            String username = JOptionPane.showInputDialog(null, "Choose a username (must include '_' and be under 6 characters):");
            if (username == null) return;

            String password = JOptionPane.showInputDialog(null, "Create a password (min 8 chars, capital, number & special char):");
            if (password == null) return;

            String cellphone = JOptionPane.showInputDialog(null, "Enter your phone number (e.g., ‪+27838968976‬):");
            if (cellphone == null) return;

            String regMessage = login.registerUser(username.trim(), password, cellphone.trim());
            JOptionPane.showMessageDialog(null, regMessage);

            if (regMessage.equals("Registration successful.")) break;
        }

        // === LOGIN PHASE (No changes required) ===
        boolean loggedIn = false;
        String loggedUsername = null;
        while (!loggedIn) {
            JOptionPane.showMessageDialog(null, "Log in to continue chatting!");

            String username = JOptionPane.showInputDialog(null, "Username:");
            if (username == null) return;

            String password = JOptionPane.showInputDialog(null, "Password:");
            if (password == null) return;

            boolean ok = login.loginUser(username.trim(), password);
            String msg = login.returnLoginStatus(ok, username.trim());
            JOptionPane.showMessageDialog(null, msg);

            if (ok) {
                loggedIn = true;
                loggedUsername = username.trim();
            }
        }

        JOptionPane.showMessageDialog(null, "Welcome back, " + loggedUsername + "! Ready to chat?");
        
        // === LOAD STORED MESSAGES AND TEST DATA POPULATION ===
        // This is necessary to satisfy Requirement 1 (populating arrays) and 3 (test data)
        populateTestData(loggedUsername);
        String messagesFilePath = System.getProperty("user.home") + "/stored_messages.json";
        Message.loadStoredMessages(messagesFilePath);
        JOptionPane.showMessageDialog(null, "Loaded " + Message.storedMessages.size() + " messages from file into Stored Messages array.");
        // ====================================================

        // === MESSAGE LIMIT INPUT (No changes required) ===
        int messagesToEnter = 0;
        while (messagesToEnter <= 0) {
            String nm = JOptionPane.showInputDialog(null, "How many *additional* messages would you like to send today (excluding the 2 test messages)?");
            if (nm == null) return;
            try {
                messagesToEnter = Integer.parseInt(nm.trim());
                if (messagesToEnter <= 0)
                    JOptionPane.showMessageDialog(null, "Please enter a number greater than zero.");
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null, "Enter a valid number.");
            }
        }

        // We use the static arrays now. The `allMessages` list is no longer the primary store.
        // We use the total count in static SENT messages array, plus the two test messages sent initially.
        int sentCount = Message.sentMessages.size();
        int totalMessagesAllowed = messagesToEnter + sentCount; // Total allowed is the new limit plus the pre-loaded sent messages.
        
        boolean quit = false;

        while (!quit) {
            // === UPDATED MAIN MENU (New options for Requirements 2.c, 2.d, 2.e, 2.f) ===
            String menu = "What would you like to do?\n"
                    + "1) Send a message\n"
                    + "2) View message summary\n"
                    + "3) Display longest sent message (Req 2.b)\n"
                    + "4) Search message by ID (Req 2.c)\n"
                    + "5) Search messages by Recipient (Req 2.d)\n"
                    + "6) Delete message by Hash (Req 2.e)\n"
                    + "7) Display Report (Req 2.f)\n"
                    + "8) Exit chat";
            String choice = JOptionPane.showInputDialog(null, menu);
            if (choice == null) return;

            switch (choice.trim()) {
                case "1":
                    // The limit is based on the total allowed vs. what is currently in the sentMessages array.
                    if (Message.sentMessages.size() >= totalMessagesAllowed) {
                        JOptionPane.showMessageDialog(null,
                                "You’ve reached your message limit for now (" + totalMessagesAllowed + " messages).");
                        break;
                    }

                    String recipient = JOptionPane.showInputDialog(null,
                            "Enter recipient’s number (e.g., +27...)");
                    if (recipient == null) break;

                    String messageText = JOptionPane.showInputDialog(null, "Type your message (max 250 chars):");
                    if (messageText == null) break;

                    if (messageText.length() > 250) {
                        JOptionPane.showMessageDialog(null,
                                "Your message is too long (max 250 characters). Please shorten it.",
                                "Error", JOptionPane.ERROR_MESSAGE);
                        break;
                    }
                    
                    // The message number should continue from the highest number used by test data (3)
                    int nextMessageNumber = 4 + Message.sentMessages.size() + Message.disregardedMessages.size() + Message.storedMessages.size();
                    Message m = new Message(nextMessageNumber, recipient.trim(), messageText);
                    
                    String actionResult = m.sendMessageViaDialog();
                    JOptionPane.showMessageDialog(null, actionResult);

                    if (m.getStatus() == Message.Status.STORED) {
                        try {
                            // Store the entire list of currently stored messages (m is already added to static list)
                            Message.storeMessagesToJson(Message.storedMessages, messagesFilePath);
                            JOptionPane.showMessageDialog(null, "Message saved to your messages file.");
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(null, "Could not save message: " + ex.getMessage());
                        }
                    }

                    JOptionPane.showMessageDialog(null, m.printMessageDetails());
                    // Arrays are updated inside m.performAction(), so no need to add here.
                    break;

                case "2":
                    JOptionPane.showMessageDialog(null, "You’ve sent " + Message.sentMessages.size() + " of your "
                            + totalMessagesAllowed + " messages today.\n"
                            + "Sent: " + Message.sentMessages.size() + "\n"
                            + "Disregarded: " + Message.disregardedMessages.size() + "\n"
                            + "Stored: " + Message.storedMessages.size());
                    break;
                    
                case "3":
                    // Requirement 2.b: Display the longest sent message.
                    Message longestMsg = Message.findLongestSentMessage();
                    if (longestMsg != null) {
                         JOptionPane.showMessageDialog(null, 
                            "Longest Sent Message:\n" + 
                            "Length: " + longestMsg.getMessageText().length() + " characters\n" +
                            "Text: " + longestMsg.getMessageText(),
                            "Longest Message", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(null, "No sent messages available.");
                    }
                    break;
                    
                case "4":
                    // Requirement 2.c: Search for a message ID and display the corresponding recipient and message.
                    String searchId = JOptionPane.showInputDialog(null, "Enter Message ID to search for:");
                    if (searchId == null) break;
                    
                    Message foundById = null;
                    // Check all three status arrays
                    List<Message> allLists = new ArrayList<>();
                    allLists.addAll(Message.sentMessages);
                    allLists.addAll(Message.disregardedMessages);
                    allLists.addAll(Message.storedMessages);
                    
                    for(Message msg : allLists) {
                        if (msg.getMessageId().equals(searchId.trim())) {
                            foundById = msg;
                            break;
                        }
                    }
                    
                    if (foundById != null) {
                        JOptionPane.showMessageDialog(null, 
                            "Message ID Found:\n" +
                            "Recipient: " + foundById.getRecipient() + "\n" +
                            "Message: " + foundById.getMessageText() + "\n" +
                            "Status: " + foundById.getStatus().name(),
                            "Search Results", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(null, "Message ID " + searchId + " not found in any array.");
                    }
                    break;
                    
                case "5":
                    // Requirement 2.d: Search for all messages sent or stored to a particular recipient.
                    String searchRecipient = JOptionPane.showInputDialog(null, 
                            "Enter Recipient Phone Number (e.g., +27...) to search for:");
                    if (searchRecipient == null) break;
                    
                    String results = Message.searchMessagesByRecipient(searchRecipient.trim());
                    JOptionPane.showMessageDialog(null, results, "Recipient Search", JOptionPane.INFORMATION_MESSAGE);
                    break;
                    
                case "6":
                    // Requirement 2.e: Delete a message using the message hash.
                    String deleteHash = JOptionPane.showInputDialog(null, 
                            "Enter Message Hash to delete (e.g., 22:1:WHEREAREYOULATE):");
                    if (deleteHash == null) break;
                    
                    String deletedText = Message.deleteMessageByHash(deleteHash.trim());
                    
                    if (deletedText != null) {
                        JOptionPane.showMessageDialog(null, 
                            "Message \"" + deletedText + "\" successfully deleted.",
                            "Deletion Success", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(null, 
                            "Message Hash " + deleteHash + " not found in any array.",
                            "Deletion Failed", JOptionPane.ERROR_MESSAGE);
                    }
                    break;
                    
                case "7":
                    // Requirement 2.f: Display a report that lists the full details of all the sent messages.
                    // The developer is the sender, as requested in the test data description.
                    StringBuilder report = new StringBuilder();
                    report.append("--- SENT MESSAGES REPORT ---\n");
                    report.append("Sender: ").append(loggedUsername).append(" (Phone: ").append(login.getRegisteredUser().getCellphone()).append(")\n\n");
                    
                    if (Message.sentMessages.isEmpty()) {
                        report.append("No messages have been sent.");
                    } else {
                        for (Message msg : Message.sentMessages) {
                            report.append("Message Hash: ").append(msg.getMessageHash()).append("\n");
                            report.append("Recipient: ").append(msg.getRecipient()).append("\n");
                            report.append("Message: ").append(msg.getMessageText()).append("\n");
                            report.append("---------------------------\n");
                        }
                    }
                    
                    // Display in a scrollable text area for better viewing
                    JTextArea textArea = new JTextArea(report.toString());
                    textArea.setEditable(false);
                    JScrollPane scrollPane = new JScrollPane(textArea);
                    scrollPane.setPreferredSize(new Dimension(500, 300));
                    JOptionPane.showMessageDialog(null, scrollPane, "Sent Messages Report", JOptionPane.PLAIN_MESSAGE);
                    break;

                case "8":
                    quit = true;
                    break;

                default:
                    JOptionPane.showMessageDialog(null, "Invalid option. Please choose a valid menu number.");
            }
        }

        JOptionPane.showMessageDialog(null,
                "Goodbye " + loggedUsername + "! Thanks for using KMQuickChat.\n"
                + "“Where every message sparks a moment.”");
    }
}