<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="chatBasePath" value="${user.role.name() eq 'AGENT' ? '/agent' : '/traveler'}" />
<c:set var="chatEndpoint" value="${pageContext.request.contextPath}${chatBasePath}/messages" />
<c:set var="dashboardUrl" value="${pageContext.request.contextPath}${chatBasePath}/dashboard?tab=messages" />

<div class="chat-workspace" id="chat-workspace"
     data-endpoint="<c:out value='${chatEndpoint}' />"
     data-dashboard-url="<c:out value='${dashboardUrl}' />"
     data-current-user-id="<c:out value='${user.id}' />"
     data-partner-id="<c:out value='${selectedPartner != null ? selectedPartner.id : 0}' />"
     data-csrf-token="<c:out value='${sessionScope.csrfToken}' />">

    <!-- Left Sidebar: Conversations -->
    <div class="chat-sidebar">
        <div class="chat-sidebar-header">
            <span>
                <c:choose>
                    <c:when test="${user.role.name() eq 'AGENT'}">Travelers</c:when>
                    <c:otherwise>Travel Agents</c:otherwise>
                </c:choose>
            </span>
            <span class="unread-badge ${unreadMessageCount > 0 ? '' : 'hidden'}" id="sidebar-unread-total">
                <c:out value="${unreadMessageCount}" />
            </span>
        </div>
        <div class="chat-conversations" id="chat-conversations-list">
            <c:forEach var="conv" items="${conversations}">
                <a href="${dashboardUrl}&partnerId=${conv.partnerId}"
                   class="chat-conv-item ${selectedPartner != null && selectedPartner.id == conv.partnerId ? 'active' : ''}"
                   data-partner-id="${conv.partnerId}">
                    <div class="chat-avatar"><c:out value="${conv.initials}" /></div>
                    <div class="chat-conv-meta">
                        <div class="chat-conv-top">
                            <span class="chat-conv-name"><c:out value="${conv.partnerName}" /></span>
                            <c:if test="${conv.unreadCount > 0}">
                                <span class="unread-badge"><c:out value="${conv.unreadCount}" /></span>
                            </c:if>
                        </div>
                        <div class="chat-conv-preview">
                            <c:choose>
                                <c:when test="${not empty conv.lastMessage}"><c:out value="${conv.lastMessage}" /></c:when>
                                <c:otherwise>Start a conversation...</c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </a>
            </c:forEach>
            <c:if test="${empty conversations}">
                <p class="text-muted" style="padding: 1rem;">No active contacts available right now.</p>
            </c:if>
        </div>
    </div>

    <!-- Right Pane: Active Conversation -->
    <div class="chat-main">
        <c:choose>
            <c:when test="${selectedPartner != null}">
                <div class="chat-header">
                    <div>
                        <h3 style="margin:0;"><c:out value="${selectedPartner.name}" /></h3>
                        <small class="text-muted"><c:out value="${selectedPartner.email}" /> • <c:out value="${selectedPartner.role}" /></small>
                    </div>
                    <span class="chat-live-pill" id="chat-live-status">● Live Sync</span>
                </div>

                <div class="chat-messages" id="chat-messages">
                    <c:forEach var="msg" items="${chatMessages}">
                        <div class="chat-bubble-row ${msg.senderId == user.id ? 'sent' : 'received'}">
                            <span class="chat-sender"><c:out value="${msg.senderName}" /></span>
                            <div class="chat-bubble"><c:out value="${msg.content}" /></div>
                            <div class="chat-meta">
                                <span><c:out value="${msg.formattedSentAt}" /></span>
                                <c:if test="${msg.senderId == user.id}">
                                    <span><c:out value="${msg.read ? '✓✓ Read' : '✓ Unread'}" /></span>
                                </c:if>
                            </div>
                        </div>
                    </c:forEach>
                    <c:if test="${empty chatMessages}">
                        <p class="text-muted" style="text-align:center; margin:auto;">No messages yet. Say hello to start the conversation!</p>
                    </c:if>
                </div>

                <div id="chat-error-banner" class="alert alert-danger" style="display:none; margin:0.5rem 1rem 0;"></div>

                <form action="${chatEndpoint}" method="post" class="chat-composer" id="chat-send-form">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="partnerId" value="<c:out value='${selectedPartner.id}' />">
                    <textarea name="content" id="chat-input" rows="2" maxlength="2000" required
                              placeholder="Write a message to <c:out value='${selectedPartner.name}' />..."></textarea>
                    <button type="submit" class="btn btn-primary" style="width:auto; padding:0.75rem 1.4rem;" id="chat-send-btn">Send</button>
                </form>
            </c:when>
            <c:otherwise>
                <div class="chat-messages" style="justify-content:center; align-items:center;">
                    <p class="text-muted">Select a conversation on the left to start chatting.</p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<script src="${pageContext.request.contextPath}/js/chat.js"></script>
