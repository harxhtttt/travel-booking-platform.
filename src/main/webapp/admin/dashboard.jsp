<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Admin Control Center — Travel Booking Platform</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E%3Crect width='32' height='32' rx='8' fill='%23071525'/%3E%3Cpath d='M25 7L14 18M25 7L18 25L14 18L7 14L25 7Z' stroke='%2314B8A6' stroke-width='2.4' stroke-linecap='round' stroke-linejoin='round' fill='none'/%3E%3C/svg%3E">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
    <header class="navbar">
        <a href="${pageContext.request.contextPath}/admin/dashboard" class="brand-mark">
            <span class="brand-icon" aria-hidden="true">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M22 2L11 13"/><path d="M22 2L15 22L11 13L2 9L22 2Z"/>
                </svg>
            </span>
            <span>VoyageLux <span class="brand-accent">Admin</span></span>
        </a>

        <div class="nav-actions">
            <span class="nav-user-pill">
                <span class="nav-avatar-dot"><c:out value="${not empty user.name ? user.name.substring(0, 1).toUpperCase() : 'A'}" /></span>
                <span><c:out value="${user.name}" /></span>
            </span>
            <form action="${pageContext.request.contextPath}/logout" method="post" style="display:inline;">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <button type="submit" class="btn btn-gold btn-sm">Logout</button>
            </form>
        </div>
    </header>

    <div class="agent-shell">
        <aside class="agent-sidebar">
            <div class="agent-profile-box">
                <h3><c:out value="${user.name}" /></h3>
                <small><c:out value="${user.email}" /></small>
                <span class="badge badge-pending" style="margin-top:0.6rem;">SYSTEM ADMIN</span>
            </div>

            <nav class="sidebar-nav" aria-label="Admin workspace navigation">
                <a href="${pageContext.request.contextPath}/admin/dashboard?section=overview"
                   class="sidebar-link ${activeSection eq 'overview' ? 'active' : ''}">
                    <span>📊 Platform Overview</span>
                </a>
                <a href="${pageContext.request.contextPath}/admin/dashboard?section=users"
                   class="sidebar-link ${activeSection eq 'users' ? 'active' : ''}">
                    <span>👥 Manage Users</span>
                    <span class="sidebar-count"><c:out value="${adminStats.totalUsers}" /></span>
                </a>
                <a href="${pageContext.request.contextPath}/admin/dashboard?section=listings"
                   class="sidebar-link ${activeSection eq 'listings' ? 'active' : ''}">
                    <span>🏨 Services &amp; Approvals</span>
                    <c:choose>
                        <c:when test="${adminStats.pendingListings > 0}">
                            <span class="unread-badge"><c:out value="${adminStats.pendingListings}" /></span>
                        </c:when>
                        <c:otherwise>
                            <span class="sidebar-count"><c:out value="${adminStats.totalListings}" /></span>
                        </c:otherwise>
                    </c:choose>
                </a>
                <a href="${pageContext.request.contextPath}/admin/dashboard?section=packages"
                   class="sidebar-link ${activeSection eq 'packages' ? 'active' : ''}">
                    <span>🎁 Travel Packages</span>
                    <span class="sidebar-count"><c:out value="${adminStats.totalPackages}" /></span>
                </a>
                <a href="${pageContext.request.contextPath}/admin/dashboard?section=bookings"
                   class="sidebar-link ${activeSection eq 'bookings' ? 'active' : ''}">
                    <span>📅 All Bookings</span>
                    <span class="sidebar-count"><c:out value="${adminStats.totalBookings}" /></span>
                </a>
                <a href="${pageContext.request.contextPath}/admin/dashboard?section=settings"
                   class="sidebar-link ${activeSection eq 'settings' ? 'active' : ''}">
                    <span>⚙️ System Settings</span>
                </a>
            </nav>
        </aside>

        <main class="agent-main">
            <c:if test="${not empty sessionScope.success}">
                <div class="alert alert-success"><span>✓ <c:out value="${sessionScope.success}" /></span></div>
                <c:remove var="success" scope="session" />
            </c:if>
            <c:if test="${not empty sessionScope.error}">
                <div class="alert alert-danger"><span>⚠ <c:out value="${sessionScope.error}" /></span></div>
                <c:remove var="error" scope="session" />
            </c:if>

            <c:choose>
                <%-- ==================== 1. PLATFORM OVERVIEW & ANALYTICS ==================== --%>
                <c:when test="${activeSection eq 'overview'}">
                    <section class="page-hero-strip">
                        <img src="${pageContext.request.contextPath}/images/login-hero.jpg" alt="" class="page-hero-bg">
                        <div>
                            <span class="hero-eyebrow">✦ Governance Command</span>
                            <h2>Platform Operations &amp; Revenue Overview</h2>
                            <p>Approve pending agent inventory, monitor booking performance, govern user roles, and configure settings.</p>
                        </div>
                        <a href="${pageContext.request.contextPath}/admin/dashboard?section=listings" class="btn btn-gold btn-sm">Review Queue (<c:out value="${adminStats.pendingListings}" />)</a>
                    </section>

                    <div class="stats-grid">
                        <div class="stat-card" style="border-top-color: var(--gold);">
                            <h3>Total Users</h3>
                            <p class="stat-value" data-counter="${adminStats.totalUsers}"><c:out value="${adminStats.totalUsers}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--teal);">
                            <h3>Travellers</h3>
                            <p class="stat-value" data-counter="${adminStats.totalTravelers}"><c:out value="${adminStats.totalTravelers}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--navy);">
                            <h3>Travel Agents</h3>
                            <p class="stat-value" data-counter="${adminStats.totalAgents}"><c:out value="${adminStats.totalAgents}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--status-approved);">
                            <h3>Total Bookings</h3>
                            <p class="stat-value" data-counter="${adminStats.totalBookings}"><c:out value="${adminStats.totalBookings}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--teal);">
                            <h3>Confirmed Revenue</h3>
                            <p class="stat-value" style="font-size: 1.85rem;">
                                ₹<fmt:formatNumber value="${adminStats.totalRevenue}" minFractionDigits="2" maxFractionDigits="2" />
                            </p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--status-rejected);">
                            <h3>Cancellations</h3>
                            <p class="stat-value" data-counter="${adminStats.cancelledBookings}"><c:out value="${adminStats.cancelledBookings}" /></p>
                        </div>
                    </div>

                    <div class="charts-grid"
                         id="admin-charts-data"
                         data-confirmed="${adminStats.confirmedBookings}"
                         data-pending="${adminStats.pendingBookings}"
                         data-cancelled="${adminStats.cancelledBookings}"
                         data-hotel-rev="${adminStats.hotelRevenue}"
                         data-flight-rev="${adminStats.flightRevenue}"
                         data-car-rev="${adminStats.carRevenue}">
                        <div class="chart-card">
                            <h4>Booking Status &amp; Cancellations</h4>
                            <div class="chart-canvas-wrap">
                                <canvas id="adminBookingDonut" width="210" height="210"></canvas>
                            </div>
                            <div class="chart-legend">
                                <span><i class="legend-dot" style="background:#14B8A6;"></i>Confirmed (<c:out value="${adminStats.confirmedBookings}" />)</span>
                                <span><i class="legend-dot" style="background:#F5B942;"></i>Pending (<c:out value="${adminStats.pendingBookings}" />)</span>
                                <span><i class="legend-dot" style="background:#ef4444;"></i>Cancelled (<c:out value="${adminStats.cancelledBookings}" />)</span>
                            </div>
                        </div>

                        <div class="chart-card">
                            <h4>Platform Revenue by Service Type (₹)</h4>
                            <div class="chart-canvas-wrap">
                                <canvas id="adminRevenueBar" width="380" height="210"></canvas>
                            </div>
                            <div class="chart-legend">
                                <span><i class="legend-dot" style="background:#14B8A6;"></i>Hotels: ₹<fmt:formatNumber value="${adminStats.hotelRevenue}" maxFractionDigits="0" /></span>
                                <span><i class="legend-dot" style="background:#F5B942;"></i>Flights: ₹<fmt:formatNumber value="${adminStats.flightRevenue}" maxFractionDigits="0" /></span>
                                <span><i class="legend-dot" style="background:#071525;"></i>Cars: ₹<fmt:formatNumber value="${adminStats.carRevenue}" maxFractionDigits="0" /></span>
                            </div>
                        </div>
                    </div>

                    <!-- Pending Listings Quick Approval Queue -->
                    <div class="card" style="margin-bottom: 1.5rem;">
                        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:0.5rem;">
                            <h3>Pending Listings for Approval (<c:out value="${adminStats.pendingListings}" />)</h3>
                            <a href="${pageContext.request.contextPath}/admin/dashboard?section=listings" class="btn btn-sm btn-primary">Manage All Services</a>
                        </div>
                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Agent</th>
                                        <th>Title</th>
                                        <th>Type</th>
                                        <th>Details</th>
                                        <th>Price</th>
                                        <th>Availability</th>
                                        <th>Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="listing" items="${pendingListings}">
                                        <tr>
                                            <td>#<c:out value="${listing.id}" /></td>
                                            <td><c:out value="${agentNames[listing.agentId]}" /> (#<c:out value="${listing.agentId}" />)</td>
                                            <td><c:out value="${listing.title}" /></td>
                                            <td>
                                                <span class="badge badge-${listing.typeLabel.toLowerCase()}"><c:out value="${listing.typeLabel}" /></span>
                                            </td>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${listing.typeLabel eq 'FLIGHT'}">
                                                        <strong><c:out value="${listing.airlineName}" /> (<c:out value="${listing.flightNumber}" />)</strong><br>
                                                        <small class="text-muted">
                                                            <c:out value="${listing.origin}" /> → <c:out value="${listing.destination}" /><br>
                                                            Dep: <c:out value="${listing.formattedDepartureTime}" /> | Arr: <c:out value="${listing.formattedArrivalTime}" />
                                                        </small>
                                                    </c:when>
                                                    <c:when test="${listing.typeLabel eq 'HOTEL'}">
                                                        City: <c:out value="${listing.city}" />
                                                    </c:when>
                                                    <c:when test="${listing.typeLabel eq 'CAR'}">
                                                        <strong><c:out value="${listing.carType}" /></strong><br>
                                                        <small class="text-muted">Pickup: <c:out value="${listing.pickupCity}" /></small>
                                                    </c:when>
                                                </c:choose>
                                            </td>
                                            <td>₹<fmt:formatNumber value="${listing.price}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                            <td><c:out value="${listing.availableCount}" /></td>
                                            <td>
                                                <form action="${pageContext.request.contextPath}/admin/approve" method="post" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="listingId" value="<c:out value='${listing.id}' />">
                                                    <input type="hidden" name="action" value="APPROVE">
                                                    <input type="hidden" name="returnSection" value="overview">
                                                    <button type="submit" class="btn btn-sm btn-success">Approve</button>
                                                </form>
                                                <form action="${pageContext.request.contextPath}/admin/approve" method="post" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="listingId" value="<c:out value='${listing.id}' />">
                                                    <input type="hidden" name="action" value="REJECT">
                                                    <input type="hidden" name="returnSection" value="overview">
                                                    <button type="submit" class="btn btn-sm btn-danger">Reject</button>
                                                </form>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty pendingListings}">
                                        <tr><td colspan="8" class="text-muted" style="text-align:center;">No pending listings awaiting approval.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <!-- Recent Platform Activity -->
                    <div class="card">
                        <h3>Recent Platform Activity</h3>
                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>Category</th>
                                        <th>Activity</th>
                                        <th>Details</th>
                                        <th>Status</th>
                                        <th>Time</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="act" items="${recentActivity}">
                                        <tr>
                                            <td><span class="badge badge-hotel"><c:out value="${act.category}" /></span></td>
                                            <td><strong><c:out value="${act.title}" /></strong></td>
                                            <td><c:out value="${act.details}" /></td>
                                            <td><span class="badge ${act.badgeClass}"><c:out value="${act.status}" /></span></td>
                                            <td><small class="text-muted"><c:out value="${act.timestamp}" /></small></td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty recentActivity}">
                                        <tr><td colspan="5" class="text-muted" style="text-align:center;">No recent activity recorded yet.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 2. USER ACCOUNT MANAGEMENT ==================== --%>
                <c:when test="${activeSection eq 'users'}">
                    <div class="card" style="margin-bottom: 1.5rem;">
                        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:0.5rem;">
                            <h3>
                                <c:choose>
                                    <c:when test="${editingUser != null}">Edit User #<c:out value="${editingUser.id}" /> (<c:out value="${editingUser.email}" />)</c:when>
                                    <c:otherwise>Create New User Account</c:otherwise>
                                </c:choose>
                            </h3>
                            <c:if test="${editingUser != null}">
                                <a href="${pageContext.request.contextPath}/admin/dashboard?section=users" class="btn btn-sm btn-secondary">Cancel Edit</a>
                            </c:if>
                        </div>

                        <form action="${pageContext.request.contextPath}/admin/manage" method="post" class="form-grid mt-4">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <c:choose>
                                <c:when test="${editingUser != null}">
                                    <input type="hidden" name="action" value="updateUser">
                                    <input type="hidden" name="userId" value="<c:out value='${editingUser.id}' />">
                                </c:when>
                                <c:otherwise>
                                    <input type="hidden" name="action" value="createUser">
                                </c:otherwise>
                            </c:choose>

                            <div class="form-group">
                                <input type="text" name="name" id="u-name" placeholder=" " required minlength="2" maxlength="100"
                                       value="<c:out value='${editingUser != null ? editingUser.name : ""}' />">
                                <label for="u-name">Full Name</label>
                            </div>
                            <div class="form-group">
                                <input type="email" name="email" id="u-email" placeholder=" " required maxlength="100"
                                       value="<c:out value='${editingUser != null ? editingUser.email : ""}' />">
                                <label for="u-email">Email Address</label>
                            </div>
                            <div class="form-group">
                                <select name="role" id="u-role" required>
                                    <option value="TRAVELER" ${editingUser != null && editingUser.role.name() eq 'TRAVELER' ? 'selected' : ''}>TRAVELER</option>
                                    <option value="AGENT" ${editingUser != null && editingUser.role.name() eq 'AGENT' ? 'selected' : ''}>AGENT</option>
                                    <option value="ADMIN" ${editingUser != null && editingUser.role.name() eq 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                                </select>
                                <label for="u-role">Role</label>
                            </div>
                            <div class="form-group">
                                <input type="password" name="password" id="u-password" placeholder=" " minlength="6" maxlength="128"
                                       ${editingUser == null ? 'required' : ''}>
                                <label for="u-password">
                                    <c:choose>
                                        <c:when test="${editingUser != null}">New Password (optional)</c:when>
                                        <c:otherwise>Password (min 6 chars)</c:otherwise>
                                    </c:choose>
                                </label>
                            </div>
                            <div style="grid-column: 1 / -1; display:flex; align-items:center; gap:1rem; flex-wrap:wrap;">
                                <label class="checkbox-pill">
                                    <input type="checkbox" name="active" value="true"
                                           <c:if test="${editingUser == null || editingUser.active}">checked</c:if>>
                                    <span>Account Active</span>
                                </label>
                                <button type="submit" class="btn btn-primary">
                                    <c:choose>
                                        <c:when test="${editingUser != null}">Save User Changes</c:when>
                                        <c:otherwise>+ Create User</c:otherwise>
                                    </c:choose>
                                </button>
                            </div>
                        </form>
                    </div>

                    <div class="card">
                        <h3>Manage Traveller, Agent &amp; Admin Accounts</h3>
                        <form action="${pageContext.request.contextPath}/admin/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="users">
                            <div class="form-group">
                                <input type="text" name="uq" id="uq" placeholder=" " value="<c:out value='${filterUq}' />">
                                <label for="uq">Search name or email...</label>
                            </div>
                            <div class="form-group">
                                <select name="urole" id="urole">
                                    <option value="">All Roles</option>
                                    <option value="TRAVELER" ${filterUrole eq 'TRAVELER' ? 'selected' : ''}>Travellers</option>
                                    <option value="AGENT" ${filterUrole eq 'AGENT' ? 'selected' : ''}>Travel Agents</option>
                                    <option value="ADMIN" ${filterUrole eq 'ADMIN' ? 'selected' : ''}>Admins</option>
                                </select>
                                <label for="urole">Role</label>
                            </div>
                            <div class="form-group">
                                <select name="uactive" id="uactive">
                                    <option value="">All Account States</option>
                                    <option value="true" ${filterUactive eq 'true' ? 'selected' : ''}>Active Only</option>
                                    <option value="false" ${filterUactive eq 'false' ? 'selected' : ''}>Deactivated Only</option>
                                </select>
                                <label for="uactive">Account Status</label>
                            </div>
                            <div style="display:flex; gap:0.5rem;">
                                <button type="submit" class="btn btn-primary">Filter</button>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?section=users" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Name</th>
                                        <th>Email</th>
                                        <th>Role</th>
                                        <th>Status</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="u" items="${usersList}">
                                        <tr>
                                            <td>#<c:out value="${u.id}" /></td>
                                            <td><strong><c:out value="${u.name}" /></strong></td>
                                            <td><c:out value="${u.email}" /></td>
                                            <td>
                                                <span class="badge ${u.role.name() eq 'ADMIN' ? 'badge-pending' : (u.role.name() eq 'AGENT' ? 'badge-flight' : 'badge-hotel')}">
                                                    <c:out value="${u.role}" />
                                                </span>
                                            </td>
                                            <td>
                                                <span class="badge ${u.active ? 'badge-approved' : 'badge-rejected'}">
                                                    <c:out value="${u.active ? 'ACTIVE' : 'DEACTIVATED'}" />
                                                </span>
                                            </td>
                                            <td>
                                                <a href="${pageContext.request.contextPath}/admin/dashboard?section=users&editUserId=${u.id}"
                                                   class="btn btn-sm btn-primary">Edit</a>
                                                <c:if test="${u.role.name() ne 'ADMIN'}">
                                                    <c:choose>
                                                        <c:when test="${u.active}">
                                                            <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;"
                                                                  onsubmit="return confirm('Deactivate this user account? They will no longer be able to log in.');">
                                                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                                <input type="hidden" name="action" value="toggleUser">
                                                                <input type="hidden" name="userId" value="<c:out value='${u.id}' />">
                                                                <input type="hidden" name="active" value="false">
                                                                <button type="submit" class="btn btn-sm btn-danger">Deactivate</button>
                                                            </form>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;">
                                                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                                <input type="hidden" name="action" value="toggleUser">
                                                                <input type="hidden" name="userId" value="<c:out value='${u.id}' />">
                                                                <input type="hidden" name="active" value="true">
                                                                <button type="submit" class="btn btn-sm btn-success">Activate</button>
                                                            </form>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </c:if>
                                                <c:if test="${u.id != user.id}">
                                                    <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;"
                                                          onsubmit="return confirm('Permanently delete this user and all their related records?');">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="action" value="deleteUser">
                                                        <input type="hidden" name="userId" value="<c:out value='${u.id}' />">
                                                        <button type="submit" class="btn btn-sm btn-secondary">Delete</button>
                                                    </form>
                                                </c:if>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty usersList}">
                                        <tr><td colspan="6" class="text-muted" style="text-align:center;">No user accounts match your filter.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 3. ALL SERVICES & APPROVALS ==================== --%>
                <c:when test="${activeSection eq 'listings'}">
                    <div class="card">
                        <h3>All Flights, Hotels &amp; Rental Cars</h3>
                        <form action="${pageContext.request.contextPath}/admin/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="listings">
                            <div class="form-group">
                                <input type="text" name="lq" id="lq" placeholder=" " value="<c:out value='${filterLq}' />">
                                <label for="lq">Search title, city, airline, route...</label>
                            </div>
                            <div class="form-group">
                                <select name="ltype" id="ltype">
                                    <option value="">All Service Types</option>
                                    <option value="HOTEL" ${filterLtype eq 'HOTEL' ? 'selected' : ''}>Hotels</option>
                                    <option value="FLIGHT" ${filterLtype eq 'FLIGHT' ? 'selected' : ''}>Flights</option>
                                    <option value="CAR" ${filterLtype eq 'CAR' ? 'selected' : ''}>Rental Cars</option>
                                </select>
                                <label for="ltype">Type</label>
                            </div>
                            <div class="form-group">
                                <select name="lstatus" id="lstatus">
                                    <option value="">All Statuses</option>
                                    <option value="PENDING" ${filterLstatus eq 'PENDING' ? 'selected' : ''}>Pending</option>
                                    <option value="APPROVED" ${filterLstatus eq 'APPROVED' ? 'selected' : ''}>Approved</option>
                                    <option value="REJECTED" ${filterLstatus eq 'REJECTED' ? 'selected' : ''}>Rejected</option>
                                </select>
                                <label for="lstatus">Approval Status</label>
                            </div>
                            <div style="display:flex; gap:0.5rem;">
                                <button type="submit" class="btn btn-primary">Filter</button>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?section=listings" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Agent</th>
                                        <th>Title</th>
                                        <th>Type</th>
                                        <th>Details</th>
                                        <th>Price</th>
                                        <th>Avail.</th>
                                        <th>Status</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="listing" items="${listingsList}">
                                        <tr>
                                            <td>#<c:out value="${listing.id}" /></td>
                                            <td><c:out value="${agentNames[listing.agentId]}" /><br><small class="text-muted">ID #<c:out value="${listing.agentId}" /></small></td>
                                            <td><c:out value="${listing.title}" /></td>
                                            <td><span class="badge badge-${listing.typeLabel.toLowerCase()}"><c:out value="${listing.typeLabel}" /></span></td>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${listing.typeLabel eq 'FLIGHT'}">
                                                        <strong><c:out value="${listing.airlineName}" /> (<c:out value="${listing.flightNumber}" />)</strong><br>
                                                        <small class="text-muted">
                                                            <c:out value="${listing.origin}" /> → <c:out value="${listing.destination}" /><br>
                                                            Dep: <c:out value="${listing.formattedDepartureTime}" />
                                                        </small>
                                                    </c:when>
                                                    <c:when test="${listing.typeLabel eq 'HOTEL'}">
                                                        City: <c:out value="${listing.city}" />
                                                    </c:when>
                                                    <c:when test="${listing.typeLabel eq 'CAR'}">
                                                        <strong><c:out value="${listing.carType}" /></strong><br>
                                                        <small class="text-muted">Pickup: <c:out value="${listing.pickupCity}" /></small>
                                                    </c:when>
                                                </c:choose>
                                            </td>
                                            <td>₹<fmt:formatNumber value="${listing.price}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                            <td><c:out value="${listing.availableCount}" /></td>
                                            <td><span class="badge badge-${listing.status.name().toLowerCase()}"><c:out value="${listing.status}" /></span></td>
                                            <td>
                                                <c:if test="${listing.status.name() eq 'PENDING'}">
                                                    <form action="${pageContext.request.contextPath}/admin/approve" method="post" style="display:inline;">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="listingId" value="<c:out value='${listing.id}' />">
                                                        <input type="hidden" name="action" value="APPROVE">
                                                        <input type="hidden" name="returnSection" value="listings">
                                                        <button type="submit" class="btn btn-sm btn-success">Approve</button>
                                                    </form>
                                                    <form action="${pageContext.request.contextPath}/admin/approve" method="post" style="display:inline;">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="listingId" value="<c:out value='${listing.id}' />">
                                                        <input type="hidden" name="action" value="REJECT">
                                                        <input type="hidden" name="returnSection" value="listings">
                                                        <button type="submit" class="btn btn-sm btn-danger">Reject</button>
                                                    </form>
                                                </c:if>
                                                <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;"
                                                      onsubmit="return confirm('Delete this listing?');">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="deleteListing">
                                                    <input type="hidden" name="listingId" value="<c:out value='${listing.id}' />">
                                                    <button type="submit" class="btn btn-sm btn-secondary">Delete</button>
                                                </form>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty listingsList}">
                                        <tr><td colspan="9" class="text-muted" style="text-align:center;">No listings match your filter.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 4. TRAVEL PACKAGES ==================== --%>
                <c:when test="${activeSection eq 'packages'}">
                    <div class="card">
                        <h3>All Travel Packages</h3>
                        <form action="${pageContext.request.contextPath}/admin/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="packages">
                            <div class="form-group">
                                <input type="text" name="pq" id="pq" placeholder=" " value="<c:out value='${filterPq}' />">
                                <label for="pq">Search package, destination...</label>
                            </div>
                            <div class="form-group">
                                <select name="pactive" id="pactive">
                                    <option value="">All Packages</option>
                                    <option value="true" ${filterPactive eq 'true' ? 'selected' : ''}>Active Only</option>
                                    <option value="false" ${filterPactive eq 'false' ? 'selected' : ''}>Inactive Only</option>
                                </select>
                                <label for="pactive">Status</label>
                            </div>
                            <div style="display:flex; gap:0.5rem;">
                                <button type="submit" class="btn btn-primary">Filter</button>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?section=packages" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Package</th>
                                        <th>Agent</th>
                                        <th>Destination &amp; Duration</th>
                                        <th>Included Services</th>
                                        <th>Price</th>
                                        <th>Status</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="pkg" items="${packagesList}">
                                        <tr>
                                            <td>#<c:out value="${pkg.id}" /></td>
                                            <td>
                                                <strong><c:out value="${pkg.name}" /></strong><br>
                                                <small class="text-muted"><c:out value="${pkg.description}" /></small>
                                            </td>
                                            <td><c:out value="${agentNames[pkg.agentId]}" /> (#<c:out value="${pkg.agentId}" />)</td>
                                            <td><c:out value="${pkg.destination}" /> • <c:out value="${pkg.durationDays}" /> Days</td>
                                            <td>
                                                <c:forEach var="inc" items="${pkg.includedListings}">
                                                    <span class="timeline-booking-tag" style="margin-bottom:0.2rem;">
                                                        <c:out value="${inc.typeLabel}" />: <c:out value="${inc.title}" />
                                                    </span>
                                                </c:forEach>
                                            </td>
                                            <td>₹<fmt:formatNumber value="${pkg.price}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                            <td>
                                                <span class="badge ${pkg.active ? 'badge-approved' : 'badge-rejected'}">
                                                    <c:out value="${pkg.active ? 'ACTIVE' : 'INACTIVE'}" />
                                                </span>
                                            </td>
                                            <td>
                                                <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="togglePackage">
                                                    <input type="hidden" name="packageId" value="<c:out value='${pkg.id}' />">
                                                    <input type="hidden" name="active" value="${!pkg.active}">
                                                    <button type="submit" class="btn btn-sm ${pkg.active ? 'btn-danger' : 'btn-success'}">
                                                        <c:out value="${pkg.active ? 'Deactivate' : 'Activate'}" />
                                                    </button>
                                                </form>
                                                <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;"
                                                      onsubmit="return confirm('Delete this travel package?');">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="deletePackage">
                                                    <input type="hidden" name="packageId" value="<c:out value='${pkg.id}' />">
                                                    <button type="submit" class="btn btn-sm btn-secondary">Delete</button>
                                                </form>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty packagesList}">
                                        <tr><td colspan="8" class="text-muted" style="text-align:center;">No travel packages match your filter.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 5. ALL BOOKINGS & CANCELLATIONS ==================== --%>
                <c:when test="${activeSection eq 'bookings'}">
                    <div class="card">
                        <h3>Platform Bookings &amp; Cancellations</h3>
                        <form action="${pageContext.request.contextPath}/admin/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="bookings">
                            <div class="form-group">
                                <input type="text" name="bq" id="bq" placeholder=" " value="<c:out value='${filterBq}' />">
                                <label for="bq">Search traveler, agent, listing, ID...</label>
                            </div>
                            <div class="form-group">
                                <select name="btype" id="btype">
                                    <option value="">All Service Types</option>
                                    <option value="HOTEL" ${filterBtype eq 'HOTEL' ? 'selected' : ''}>Hotels</option>
                                    <option value="FLIGHT" ${filterBtype eq 'FLIGHT' ? 'selected' : ''}>Flights</option>
                                    <option value="CAR" ${filterBtype eq 'CAR' ? 'selected' : ''}>Rental Cars</option>
                                </select>
                                <label for="btype">Service Type</label>
                            </div>
                            <div class="form-group">
                                <select name="bstatus" id="bstatus">
                                    <option value="">All Statuses</option>
                                    <option value="CONFIRMED" ${filterBstatus eq 'CONFIRMED' ? 'selected' : ''}>Confirmed</option>
                                    <option value="PENDING" ${filterBstatus eq 'PENDING' ? 'selected' : ''}>Pending</option>
                                    <option value="CANCELLED" ${filterBstatus eq 'CANCELLED' ? 'selected' : ''}>Cancelled</option>
                                </select>
                                <label for="bstatus">Booking Status</label>
                            </div>
                            <div style="display:flex; gap:0.5rem;">
                                <button type="submit" class="btn btn-primary">Filter</button>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?section=bookings" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Traveler</th>
                                        <th>Agent</th>
                                        <th>Service</th>
                                        <th>Dates</th>
                                        <th>Amount</th>
                                        <th>Booked At</th>
                                        <th>Status</th>
                                        <th>Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="bv" items="${bookingsList}">
                                        <tr>
                                            <td>#<c:out value="${bv.bookingId}" /></td>
                                            <td>
                                                <strong><c:out value="${bv.travelerName}" /></strong><br>
                                                <small class="text-muted"><c:out value="${bv.travelerEmail}" /></small>
                                            </td>
                                            <td><c:out value="${bv.agentName}" /></td>
                                            <td>
                                                <span class="badge badge-${bv.listingType.name().toLowerCase()}"><c:out value="${bv.listingType}" /></span>
                                                <c:out value="${bv.listingTitle}" />
                                            </td>
                                            <td><c:out value="${bv.startDate}" /> → <c:out value="${bv.endDate}" /></td>
                                            <td>₹<fmt:formatNumber value="${bv.totalPrice}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                            <td><small class="text-muted"><c:out value="${bv.formattedBookedAt}" /></small></td>
                                            <td><span class="badge badge-${bv.status.name().toLowerCase()}"><c:out value="${bv.status}" /></span></td>
                                            <td>
                                                <c:if test="${bv.status.name() eq 'PENDING'}">
                                                    <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="action" value="updateBooking">
                                                        <input type="hidden" name="bookingId" value="<c:out value='${bv.bookingId}' />">
                                                        <input type="hidden" name="status" value="CONFIRMED">
                                                        <button type="submit" class="btn btn-sm btn-success">Confirm</button>
                                                    </form>
                                                </c:if>
                                                <c:if test="${bv.status.name() ne 'CANCELLED'}">
                                                    <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;"
                                                          onsubmit="return confirm('Cancel this booking? Availability will be restored.');">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="action" value="updateBooking">
                                                        <input type="hidden" name="bookingId" value="<c:out value='${bv.bookingId}' />">
                                                        <input type="hidden" name="status" value="CANCELLED">
                                                        <button type="submit" class="btn btn-sm btn-danger">Cancel</button>
                                                    </form>
                                                </c:if>
                                                <c:if test="${bv.status.name() eq 'CANCELLED'}">
                                                    <span class="text-muted">Cancelled</span>
                                                </c:if>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty bookingsList}">
                                        <tr><td colspan="9" class="text-muted" style="text-align:center;">No bookings match your search.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 6. PERSISTENT SYSTEM SETTINGS ==================== --%>
                <c:when test="${activeSection eq 'settings'}">
                    <div class="card" style="margin-bottom: 1.5rem;">
                        <h3>Add or Update System Setting</h3>
                        <form action="${pageContext.request.contextPath}/admin/manage" method="post" class="form-grid mt-4">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="action" value="saveSetting">
                            <div class="form-group">
                                <input type="text" name="settingKey" id="s-key" placeholder=" " required maxlength="100" pattern="[a-z0-9_.-]{2,100}">
                                <label for="s-key">Setting Key (e.g., support_email)</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="settingValue" id="s-value" placeholder=" " required maxlength="255">
                                <label for="s-value">Setting Value</label>
                            </div>
                            <div>
                                <button type="submit" class="btn btn-primary">Save Setting</button>
                            </div>
                        </form>
                    </div>

                    <div class="card">
                        <h3>Configured Platform Settings</h3>
                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Setting Key</th>
                                        <th>Current Value (Edit &amp; Save)</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="st" items="${settingsList}">
                                        <tr>
                                            <td>#<c:out value="${st.id}" /></td>
                                            <td><code><c:out value="${st.settingKey}" /></code></td>
                                            <td>
                                                <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:flex; gap:0.5rem; align-items:center;">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="saveSetting">
                                                    <input type="hidden" name="settingKey" value="<c:out value='${st.settingKey}' />">
                                                    <input type="text" name="settingValue" value="<c:out value='${st.settingValue}' />" required maxlength="255"
                                                           style="padding:0.5rem 0.75rem; border:1.5px solid #cbd5e1; border-radius:8px; min-width:220px;">
                                                    <button type="submit" class="btn btn-sm btn-success">Save</button>
                                                </form>
                                            </td>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${st.settingKey eq 'site_name' or st.settingKey eq 'max_bookings_per_traveler'}">
                                                        <span class="badge badge-hotel">Core Setting</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <form action="${pageContext.request.contextPath}/admin/manage" method="post" style="display:inline;"
                                                              onsubmit="return confirm('Delete this system setting?');">
                                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                            <input type="hidden" name="action" value="deleteSetting">
                                                            <input type="hidden" name="settingKey" value="<c:out value='${st.settingKey}' />">
                                                            <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                                        </form>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty settingsList}">
                                        <tr><td colspan="4" class="text-muted" style="text-align:center;">No system settings configured.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>
            </c:choose>
        </main>
    </div>

    <script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
