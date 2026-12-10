package com.travel.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Summary metadata for a conversation thread in the chat sidebar. */
public class ConversationSummary {
    private static final DateTimeFormatter SHORT_FMT = DateTimeFormatter.ofPattern("dd MMM, hh:mm a");

    private int partnerId;
    private String partnerName;
    private String partnerEmail;
    private Role partnerRole;
    private String lastMessage;
    private LocalDateTime lastSentAt;
    private int unreadCount;

    public ConversationSummary(int partnerId, String partnerName, String partnerEmail, Role partnerRole,
                               String lastMessage, LocalDateTime lastSentAt, int unreadCount) {
        this.partnerId = partnerId;
        this.partnerName = partnerName;
        this.partnerEmail = partnerEmail;
        this.partnerRole = partnerRole;
        this.lastMessage = lastMessage;
        this.lastSentAt = lastSentAt;
        this.unreadCount = unreadCount;
    }

    public int getPartnerId() { return partnerId; }
    public String getPartnerName() { return partnerName; }
    public String getPartnerEmail() { return partnerEmail; }
    public Role getPartnerRole() { return partnerRole; }
    public String getLastMessage() { return lastMessage; }
    public LocalDateTime getLastSentAt() { return lastSentAt; }
    public int getUnreadCount() { return unreadCount; }

    public String getFormattedLastSentAt() {
        return lastSentAt != null ? lastSentAt.format(SHORT_FMT) : "";
    }

    public String getInitials() {
        if (partnerName == null || partnerName.trim().isEmpty()) return "?";
        String[] parts = partnerName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }
}
