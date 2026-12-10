(function () {
    const workspace = document.getElementById('chat-workspace');
    if (!workspace) return;

    const endpoint = workspace.getAttribute('data-endpoint');
    const dashboardUrl = workspace.getAttribute('data-dashboard-url');
    const currentUserId = parseInt(workspace.getAttribute('data-current-user-id'), 10);
    const partnerId = parseInt(workspace.getAttribute('data-partner-id'), 10);
    const csrfToken = workspace.getAttribute('data-csrf-token');

    const messagesContainer = document.getElementById('chat-messages');
    const convContainer = document.getElementById('chat-conversations-list');
    const sendForm = document.getElementById('chat-send-form');
    const chatInput = document.getElementById('chat-input');
    const sendBtn = document.getElementById('chat-send-btn');
    const errorBanner = document.getElementById('chat-error-banner');
    const navBadge = document.getElementById('nav-unread-badge');
    const sidebarTotal = document.getElementById('sidebar-unread-total');

    let isSending = false;
    let lastSignature = '';

    function scrollToBottom() {
        if (messagesContainer) {
            messagesContainer.scrollTop = messagesContainer.scrollHeight;
        }
    }

    function showError(msg) {
        if (!errorBanner) return;
        errorBanner.textContent = msg;
        errorBanner.style.display = msg ? 'block' : 'none';
    }

    function updateUnreadBadges(totalUnread) {
        [navBadge, sidebarTotal].forEach(badge => {
            if (!badge) return;
            badge.textContent = String(totalUnread);
            if (totalUnread > 0) {
                badge.classList.remove('hidden');
            } else {
                badge.classList.add('hidden');
            }
        });
    }

    function renderConversations(conversations) {
        if (!convContainer || !Array.isArray(conversations)) return;
        convContainer.innerHTML = '';
        if (conversations.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'text-muted';
            empty.style.padding = '1rem';
            empty.textContent = 'No active contacts available right now.';
            convContainer.appendChild(empty);
            return;
        }

        conversations.forEach(conv => {
            const item = document.createElement('a');
            item.href = dashboardUrl + '&partnerId=' + encodeURIComponent(conv.partnerId);
            item.className = 'chat-conv-item' + (conv.partnerId === partnerId ? ' active' : '');

            const avatar = document.createElement('div');
            avatar.className = 'chat-avatar';
            avatar.textContent = conv.initials || '?';

            const meta = document.createElement('div');
            meta.className = 'chat-conv-meta';

            const top = document.createElement('div');
            top.className = 'chat-conv-top';

            const name = document.createElement('span');
            name.className = 'chat-conv-name';
            name.textContent = conv.partnerName;
            top.appendChild(name);

            if (conv.unreadCount > 0) {
                const badge = document.createElement('span');
                badge.className = 'unread-badge';
                badge.textContent = String(conv.unreadCount);
                top.appendChild(badge);
            }

            const preview = document.createElement('div');
            preview.className = 'chat-conv-preview';
            preview.textContent = conv.lastMessage ? conv.lastMessage : 'Start a conversation...';

            meta.appendChild(top);
            meta.appendChild(preview);
            item.appendChild(avatar);
            item.appendChild(meta);
            convContainer.appendChild(item);
        });
    }

    function renderMessages(messages) {
        if (!messagesContainer || !Array.isArray(messages)) return;
        const signature = messages.map(m => m.id + ':' + m.read).join('|');
        if (signature === lastSignature) return;

        const nearBottom = (messagesContainer.scrollHeight - messagesContainer.scrollTop - messagesContainer.clientHeight) < 80;
        const firstRender = lastSignature === '';
        lastSignature = signature;

        messagesContainer.innerHTML = '';
        if (messages.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'text-muted';
            empty.style.textAlign = 'center';
            empty.style.margin = 'auto';
            empty.textContent = 'No messages yet. Say hello to start the conversation!';
            messagesContainer.appendChild(empty);
            return;
        }

        messages.forEach(msg => {
            const isSent = msg.senderId === currentUserId;
            const row = document.createElement('div');
            row.className = 'chat-bubble-row ' + (isSent ? 'sent' : 'received');

            const sender = document.createElement('span');
            sender.className = 'chat-sender';
            sender.textContent = msg.senderName;

            const bubble = document.createElement('div');
            bubble.className = 'chat-bubble';
            bubble.textContent = msg.content;

            const meta = document.createElement('div');
            meta.className = 'chat-meta';

            const timeSpan = document.createElement('span');
            timeSpan.textContent = msg.sentAt;
            meta.appendChild(timeSpan);

            if (isSent) {
                const readSpan = document.createElement('span');
                readSpan.textContent = msg.read ? '✓✓ Read' : '✓ Unread';
                meta.appendChild(readSpan);
            }

            row.appendChild(sender);
            row.appendChild(bubble);
            row.appendChild(meta);
            messagesContainer.appendChild(row);
        });

        if (firstRender || nearBottom) {
            scrollToBottom();
        }
    }

    // Poll server every 4 seconds for new messages without reloading the page
    async function refreshConversation() {
        if (isSending) return;
        try {
            const query = partnerId > 0
                ? '?format=json&partnerId=' + encodeURIComponent(partnerId)
                : '?format=json';
            const res = await fetch(endpoint + query, { credentials: 'same-origin' });
            if (!res.ok) return;
            const data = await res.json();
            if (!data.ok) return;
            updateUnreadBadges(data.totalUnread);
            renderConversations(data.conversations);
            if (partnerId > 0) {
                renderMessages(data.messages);
            }
        } catch (err) {
            // Silent retry on next interval
        }
    }

    // Send new message via AJAX POST including the per-session CSRF token
    if (sendForm && chatInput) {
        chatInput.addEventListener('keydown', (e) => {
            if (e.key === 'Enter' && !e.shiftKey) {
                e.preventDefault();
                sendForm.requestSubmit();
            }
        });

        sendForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const content = chatInput.value.trim();
            if (!content || isSending) return;

            isSending = true;
            sendBtn.disabled = true;
            showError('');

            try {
                const body = new URLSearchParams({
                    csrfToken: csrfToken,
                    partnerId: String(partnerId),
                    content: content,
                    ajax: '1'
                });
                const res = await fetch(endpoint, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                    credentials: 'same-origin',
                    body: body.toString()
                });
                const data = await res.json();
                if (!res.ok || !data.ok) {
                    showError(data.error || 'Could not send message.');
                } else {
                    chatInput.value = '';
                    lastSignature = '';
                    updateUnreadBadges(data.totalUnread);
                    renderConversations(data.conversations);
                    renderMessages(data.messages);
                    scrollToBottom();
                }
            } catch (err) {
                showError('Network error while sending message. Please try again.');
            } finally {
                isSending = false;
                sendBtn.disabled = false;
                chatInput.focus();
            }
        });
    }

    scrollToBottom();
    setInterval(refreshConversation, 4000);
})();
