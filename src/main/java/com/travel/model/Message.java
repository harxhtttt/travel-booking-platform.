package com.travel.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Represents a direct in-app chat message between a traveler and a travel agent. */
public class Message {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private int id;
    private int senderId;
    private int receiverId;
    private String senderName;
    private String receiverName;
    private String content;
    private boolean read;
    private LocalDateTime sentAt;

    public Message() {}

    public Message(int id, int senderId, int receiverId, String senderName, String receiverName,
                   String content, boolean read, LocalDateTime sentAt) {
        this.id = id;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.senderName = senderName;
        this.receiverName = receiverName;
        this.content = content;
        this.read = read;
        this.sentAt = sentAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public int getReceiverId() { return receiverId; }
    public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    public String getFormattedSentAt() {
        return sentAt != null ? sentAt.format(DISPLAY_FMT) : "";
    }
}
