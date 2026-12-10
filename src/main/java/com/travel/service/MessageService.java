package com.travel.service;

import com.travel.dao.MessageDao;
import com.travel.dao.UserDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.ConversationSummary;
import com.travel.model.Message;
import com.travel.model.Role;
import com.travel.model.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Business logic and access control for traveler-to-agent messaging. */
public class MessageService {
    private static final int MAX_MESSAGE_LENGTH = 2000;

    private final MessageDao messageDao = new MessageDao();
    private final UserDao userDao = new UserDao();

    public Message sendMessage(User sender, int receiverId, String rawContent) throws TravelException {
        validateParticipant(sender);
        if (receiverId <= 0 || receiverId == sender.getId()) {
            throw new InvalidBookingException("Please select a valid recipient.");
        }

        User receiver = userDao.findById(receiverId);
        validateAllowedPair(sender, receiver);

        String content = rawContent == null ? "" : rawContent.trim();
        if (content.isEmpty() || content.length() > MAX_MESSAGE_LENGTH) {
            throw new InvalidBookingException("Message must be between 1 and " + MAX_MESSAGE_LENGTH + " characters.");
        }

        Message msg = new Message(
            0, sender.getId(), receiver.getId(),
            sender.getName(), receiver.getName(),
            content, false, LocalDateTime.now()
        );
        messageDao.save(msg);
        return msg;
    }

    public List<Message> getConversation(User currentUser, int partnerId, boolean markAsRead) throws TravelException {
        validateParticipant(currentUser);
        if (partnerId <= 0 || partnerId == currentUser.getId()) {
            throw new UnauthorizedActionException("Invalid conversation partner.");
        }

        User partner = userDao.findById(partnerId);
        validateAllowedPair(currentUser, partner);

        if (markAsRead) {
            messageDao.markConversationAsRead(currentUser.getId(), partnerId);
        }
        return messageDao.findConversation(currentUser.getId(), partnerId);
    }

    public User getAuthorizedPartner(User currentUser, int partnerId) throws TravelException {
        validateParticipant(currentUser);
        User partner = userDao.findById(partnerId);
        validateAllowedPair(currentUser, partner);
        return partner;
    }

    public List<ConversationSummary> getConversations(User currentUser) throws TravelException {
        validateParticipant(currentUser);
        Role partnerRole = (currentUser.getRole() == Role.TRAVELER) ? Role.AGENT : Role.TRAVELER;
        List<User> partners = userDao.findActiveByRole(partnerRole);

        List<ConversationSummary> summaries = new ArrayList<>();
        for (User partner : partners) {
            if (partner.getId() == currentUser.getId()) continue;
            Message latest = messageDao.findLatestMessageBetween(currentUser.getId(), partner.getId());
            int unread = messageDao.countUnreadFromPartner(currentUser.getId(), partner.getId());
            summaries.add(new ConversationSummary(
                partner.getId(),
                partner.getName(),
                partner.getEmail(),
                partner.getRole(),
                latest != null ? latest.getContent() : "",
                latest != null ? latest.getSentAt() : null,
                unread
            ));
        }

        summaries.sort(
            Comparator.comparingInt(ConversationSummary::getUnreadCount).reversed()
                .thenComparing(ConversationSummary::getLastSentAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ConversationSummary::getPartnerName, String.CASE_INSENSITIVE_ORDER)
        );
        return summaries;
    }

    public int getTotalUnreadCount(int userId) {
        if (userId <= 0) return 0;
        return messageDao.countTotalUnread(userId);
    }

    private void validateParticipant(User user) throws UnauthorizedActionException {
        if (user == null || !user.isActive()) {
            throw new UnauthorizedActionException("Active authenticated user is required.");
        }
        if (user.getRole() != Role.TRAVELER && user.getRole() != Role.AGENT) {
            throw new UnauthorizedActionException("Only travelers and travel agents can access private conversations.");
        }
    }

    private void validateAllowedPair(User currentUser, User partner) throws UnauthorizedActionException {
        if (partner == null || !partner.isActive() || partner.getId() == currentUser.getId()) {
            throw new UnauthorizedActionException("Conversation partner not found or unavailable.");
        }
        boolean validPair = (currentUser.getRole() == Role.TRAVELER && partner.getRole() == Role.AGENT)
            || (currentUser.getRole() == Role.AGENT && partner.getRole() == Role.TRAVELER);
        if (!validPair) {
            throw new UnauthorizedActionException("You are not authorized to access private conversations with this user.");
        }
    }
}
