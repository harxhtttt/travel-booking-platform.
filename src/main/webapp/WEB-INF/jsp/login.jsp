<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign In — Travel Booking Platform</title>
    <link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E%3Crect width='32' height='32' rx='8' fill='%23071525'/%3E%3Cpath d='M25 7L14 18M25 7L18 25L14 18L7 14L25 7Z' stroke='%2314B8A6' stroke-width='2.4' stroke-linecap='round' stroke-linejoin='round' fill='none'/%3E%3C/svg%3E">
    <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/login.css">
</head>
<body class="split-auth-page">
    <main class="split-card">
        <!-- Left Cinematic Travel Photography Showcase -->
        <section class="split-left" aria-label="Travel destination showcase">
            <img src="${pageContext.request.contextPath}/images/login-hero.jpg"
                 alt="Twilight infinity resort overlooking turquoise ocean horizon"
                 class="split-left-photo">
            <div class="split-left-scrim" aria-hidden="true"></div>

            <a href="${pageContext.request.contextPath}/" class="split-brand">
                <span class="split-brand-badge" aria-hidden="true">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                        <path d="M22 2L11 13"/><path d="M22 2L15 22L11 13L2 9L22 2Z"/>
                    </svg>
                </span>
                <span>VoyageLux <span style="color:#F5B942;">Travel</span></span>
            </a>

            <div class="split-left-copy">
                <span class="split-kicker">✦ Seamless Global &amp; Domestic Booking</span>
                <h1>Every Stay, Flight &amp; Coastal Drive in One Place</h1>
                <p>Sign in to manage verified reservations, plan day-by-day travel itineraries, and message travel agents live.</p>
                <div class="split-highlights">
                    <span class="split-pill">🏨 Hotels</span>
                    <span class="split-pill">✈️ Flights</span>
                    <span class="split-pill">🚗 Rental Cars</span>
                    <span class="split-pill">🗓️ Itineraries</span>
                </div>
            </div>
        </section>

        <!-- Right Login Form Panel -->
        <section class="split-right" aria-label="Account login">
            <div class="auth-header">
                <h2>Welcome back</h2>
                <p>Sign in with your account credentials to continue.</p>
            </div>

            <c:if test="${not empty error}">
                <div class="auth-alert auth-alert-danger" id="login-error"><c:out value="${error}" /></div>
            </c:if>
            <c:if test="${not empty param.msg}">
                <div class="auth-alert auth-alert-success"><c:out value="${param.msg}" /></div>
            </c:if>

            <form action="${pageContext.request.contextPath}/login" method="POST" id="login-form">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">

                <div class="auth-field <c:if test='${not empty error}'>has-error</c:if>">
                    <label for="email" class="auth-label">Email Address</label>
                    <div class="auth-input-wrap">
                        <input type="email" name="email" id="email" class="auth-input"
                               placeholder="you@example.com" required autocomplete="email">
                    </div>
                </div>

                <div class="auth-field <c:if test='${not empty error}'>has-error</c:if>">
                    <label for="password" class="auth-label">Password</label>
                    <div class="auth-input-wrap">
                        <input type="password" name="password" id="password" class="auth-input with-toggle"
                               placeholder="Enter your password" required autocomplete="current-password">
                        <button type="button" class="password-toggle" id="toggle-password" aria-label="Show or hide password">
                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                                <circle cx="12" cy="12" r="3"></circle>
                            </svg>
                        </button>
                    </div>
                </div>

                <button type="submit" class="auth-submit-btn" id="submit-btn">Sign In →</button>
            </form>

            <div class="auth-footer">
                New to the platform? <a href="${pageContext.request.contextPath}/register">Create a traveler account</a>
            </div>
        </section>
    </main>

    <script>
        (function () {
            const passwordInput = document.getElementById('password');
            const toggleBtn = document.getElementById('toggle-password');
            const submitBtn = document.getElementById('submit-btn');
            const form = document.getElementById('login-form');
            let visible = false;

            if (toggleBtn && passwordInput) {
                toggleBtn.addEventListener('click', () => {
                    visible = !visible;
                    passwordInput.type = visible ? 'text' : 'password';
                    toggleBtn.innerHTML = visible
                        ? '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"></path><line x1="1" y1="1" x2="23" y2="23"></line></svg>'
                        : '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path><circle cx="12" cy="12" r="3"></circle></svg>';
                });
            }

            if (form && submitBtn) {
                form.addEventListener('submit', () => {
                    submitBtn.disabled = true;
                    submitBtn.textContent = 'Signing in...';
                });
            }

            window.addEventListener('pageshow', (event) => {
                if (event.persisted) {
                    window.location.reload();
                }
            });
        })();
    </script>
</body>
</html>
