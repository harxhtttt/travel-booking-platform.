<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Travel Agent Portal — Travel Booking Platform</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E%3Crect width='32' height='32' rx='8' fill='%23071525'/%3E%3Cpath d='M25 7L14 18M25 7L18 25L14 18L7 14L25 7Z' stroke='%2314B8A6' stroke-width='2.4' stroke-linecap='round' stroke-linejoin='round' fill='none'/%3E%3C/svg%3E">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
    <header class="navbar">
        <a href="${pageContext.request.contextPath}/agent/dashboard" class="brand-mark">
            <span class="brand-icon" aria-hidden="true">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M22 2L11 13"/><path d="M22 2L15 22L11 13L2 9L22 2Z"/>
                </svg>
            </span>
            <span>VoyageLux <span class="brand-accent">Agent</span></span>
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
                <span class="badge badge-approved" style="margin-top:0.6rem;">TRAVEL AGENT</span>
            </div>

            <nav class="sidebar-nav" aria-label="Agent workspace navigation">
                <a href="${pageContext.request.contextPath}/agent/dashboard?section=overview"
                   class="sidebar-link ${activeSection eq 'overview' ? 'active' : ''}">
                    <span>📊 Overview &amp; Stats</span>
                </a>
                <a href="${pageContext.request.contextPath}/agent/dashboard?section=listings"
                   class="sidebar-link ${activeSection eq 'listings' ? 'active' : ''}">
                    <span>🏨 Manage Listings</span>
                    <span class="sidebar-count"><c:out value="${agentStats.totalListings}" /></span>
                </a>
                <a href="${pageContext.request.contextPath}/agent/dashboard?section=packages"
                   class="sidebar-link ${activeSection eq 'packages' ? 'active' : ''}">
                    <span>🎁 Travel Packages</span>
                    <span class="sidebar-count"><c:out value="${agentStats.totalPackages}" /></span>
                </a>
                <a href="${pageContext.request.contextPath}/agent/dashboard?section=bookings"
                   class="sidebar-link ${activeSection eq 'bookings' ? 'active' : ''}">
                    <span>📅 Service Bookings</span>
                    <span class="sidebar-count"><c:out value="${agentStats.totalBookings}" /></span>
                </a>
                <a href="${pageContext.request.contextPath}/agent/dashboard?section=messages"
                   class="sidebar-link ${activeSection eq 'messages' ? 'active' : ''}">
                    <span>💬 Traveller Enquiries</span>
                    <span class="unread-badge ${unreadMessageCount > 0 ? '' : 'hidden'}" id="nav-unread-badge">
                        <c:out value="${unreadMessageCount != null ? unreadMessageCount : 0}" />
                    </span>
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
                <%-- ==================== 1. OVERVIEW & ANALYTICS ==================== --%>
                <c:when test="${activeSection eq 'overview'}">
                    <section class="page-hero-strip">
                        <img src="${pageContext.request.contextPath}/images/login-hero.jpg" alt="" class="page-hero-bg">
                        <div>
                            <span class="hero-eyebrow">✦ Partner Operations</span>
                            <h2>Agent Performance Overview</h2>
                            <p>Monitor live bookings, service revenue, and respond promptly to traveler enquiries.</p>
                        </div>
                        <a href="${pageContext.request.contextPath}/agent/dashboard?section=listings" class="btn btn-gold btn-sm">+ Submit New Listing</a>
                    </section>

                    <div class="stats-grid">
                        <div class="stat-card" style="border-top-color: var(--navy);">
                            <h3>Total Bookings</h3>
                            <p class="stat-value" data-counter="${agentStats.totalBookings}"><c:out value="${agentStats.totalBookings}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--status-approved);">
                            <h3>Confirmed</h3>
                            <p class="stat-value" data-counter="${agentStats.confirmedBookings}"><c:out value="${agentStats.confirmedBookings}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--status-rejected);">
                            <h3>Cancelled</h3>
                            <p class="stat-value" data-counter="${agentStats.cancelledBookings}"><c:out value="${agentStats.cancelledBookings}" /></p>
                        </div>
                        <div class="stat-card" style="border-top-color: var(--teal);">
                            <h3>Confirmed Revenue</h3>
                            <p class="stat-value" style="font-size: 1.85rem;">
                                ₹<fmt:formatNumber value="${agentStats.totalRevenue}" minFractionDigits="2" maxFractionDigits="2" />
                            </p>
                        </div>
                    </div>

                    <div class="charts-grid"
                         id="agent-charts-data"
                         data-confirmed="${agentStats.confirmedBookings}"
                         data-pending="${agentStats.pendingBookings}"
                         data-cancelled="${agentStats.cancelledBookings}"
                         data-hotel-rev="${agentStats.hotelRevenue}"
                         data-flight-rev="${agentStats.flightRevenue}"
                         data-car-rev="${agentStats.carRevenue}">
                        <div class="chart-card">
                            <h4>Bookings by Status</h4>
                            <div class="chart-canvas-wrap">
                                <canvas id="statusDonutChart" width="210" height="210"></canvas>
                            </div>
                            <div class="chart-legend">
                                <span><i class="legend-dot" style="background:#14B8A6;"></i>Confirmed (<c:out value="${agentStats.confirmedBookings}" />)</span>
                                <span><i class="legend-dot" style="background:#F5B942;"></i>Pending (<c:out value="${agentStats.pendingBookings}" />)</span>
                                <span><i class="legend-dot" style="background:#ef4444;"></i>Cancelled (<c:out value="${agentStats.cancelledBookings}" />)</span>
                            </div>
                        </div>

                        <div class="chart-card">
                            <h4>Confirmed Revenue by Service Type (₹)</h4>
                            <div class="chart-canvas-wrap">
                                <canvas id="revenueBarChart" width="380" height="210"></canvas>
                            </div>
                            <div class="chart-legend">
                                <span><i class="legend-dot" style="background:#14B8A6;"></i>Hotels: ₹<fmt:formatNumber value="${agentStats.hotelRevenue}" maxFractionDigits="0" /></span>
                                <span><i class="legend-dot" style="background:#F5B942;"></i>Flights: ₹<fmt:formatNumber value="${agentStats.flightRevenue}" maxFractionDigits="0" /></span>
                                <span><i class="legend-dot" style="background:#071525;"></i>Cars: ₹<fmt:formatNumber value="${agentStats.carRevenue}" maxFractionDigits="0" /></span>
                            </div>
                        </div>
                    </div>

                    <div class="card">
                        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:0.5rem;">
                            <h3>Recent Bookings &amp; Customer Activity</h3>
                            <a href="${pageContext.request.contextPath}/agent/dashboard?section=bookings" class="btn btn-sm btn-primary">View All Bookings</a>
                        </div>
                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>Booking</th>
                                        <th>Customer</th>
                                        <th>Service</th>
                                        <th>Dates</th>
                                        <th>Amount</th>
                                        <th>Status</th>
                                        <th>Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="bv" items="${recentBookings}">
                                        <tr>
                                            <td>
                                                #<c:out value="${bv.bookingId}" /><br>
                                                <small class="text-muted"><c:out value="${bv.formattedBookedAt}" /></small>
                                            </td>
                                            <td>
                                                <strong><c:out value="${bv.travelerName}" /></strong><br>
                                                <small class="text-muted"><c:out value="${bv.travelerEmail}" /></small>
                                            </td>
                                            <td>
                                                <span class="badge badge-${bv.listingType.name().toLowerCase()}"><c:out value="${bv.listingType}" /></span>
                                                <c:out value="${bv.listingTitle}" />
                                            </td>
                                            <td><c:out value="${bv.startDate}" /> → <c:out value="${bv.endDate}" /></td>
                                            <td>₹<fmt:formatNumber value="${bv.totalPrice}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                            <td>
                                                <span class="badge badge-${bv.status.name().toLowerCase()}"><c:out value="${bv.status}" /></span>
                                            </td>
                                            <td>
                                                <c:if test="${bv.status.name() eq 'PENDING'}">
                                                    <form action="${pageContext.request.contextPath}/agent/bookings/manage" method="post" style="display:inline;">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="bookingId" value="<c:out value='${bv.bookingId}' />">
                                                        <input type="hidden" name="action" value="CONFIRM">
                                                        <input type="hidden" name="returnSection" value="overview">
                                                        <button type="submit" class="btn btn-sm btn-success">Confirm</button>
                                                    </form>
                                                </c:if>
                                                <c:if test="${bv.status.name() ne 'CANCELLED'}">
                                                    <form action="${pageContext.request.contextPath}/agent/bookings/manage" method="post" style="display:inline;"
                                                          onsubmit="return confirm('Cancel this booking? Availability will be restored.');">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="bookingId" value="<c:out value='${bv.bookingId}' />">
                                                        <input type="hidden" name="action" value="CANCEL">
                                                        <input type="hidden" name="returnSection" value="overview">
                                                        <button type="submit" class="btn btn-sm btn-danger">Cancel</button>
                                                    </form>
                                                </c:if>
                                                <c:if test="${bv.status.name() eq 'CANCELLED'}">
                                                    <span class="text-muted">—</span>
                                                </c:if>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty recentBookings}">
                                        <tr><td colspan="7" class="text-muted" style="text-align:center;">No customer bookings yet.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 2. MANAGE LISTINGS ==================== --%>
                <c:when test="${activeSection eq 'listings'}">
                    <c:if test="${editingListing != null}">
                        <div class="card" style="margin-bottom: 1.5rem; border-top: 4px solid var(--gold);">
                            <div style="display:flex; justify-content:space-between; align-items:center;">
                                <h3>Edit Listing #<c:out value="${editingListing.id}" /> (<c:out value="${editingListing.typeLabel}" />)</h3>
                                <a href="${pageContext.request.contextPath}/agent/dashboard?section=listings" class="btn btn-sm btn-secondary">Cancel Edit</a>
                            </div>
                            <form action="${pageContext.request.contextPath}/agent/listings/manage" method="post" class="form-grid mt-4">
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="update">
                                <input type="hidden" name="listingId" value="<c:out value='${editingListing.id}' />">
                                <div class="form-group">
                                    <input type="text" name="title" id="edit-title" placeholder=" " required maxlength="150"
                                           value="<c:out value='${editingListing.title}' />">
                                    <label for="edit-title">Listing Title</label>
                                </div>
                                <div class="form-group">
                                    <input type="number" step="0.01" min="1" name="price" id="edit-price" placeholder=" " required
                                           value="<c:out value='${editingListing.price}' />">
                                    <label for="edit-price">Price (₹ INR)</label>
                                </div>
                                <div class="form-group">
                                    <input type="number" min="0" max="10000" name="availableCount" id="edit-avail" placeholder=" " required
                                           value="<c:out value='${editingListing.availableCount}' />">
                                    <label for="edit-avail">Available Count</label>
                                </div>
                                <div>
                                    <button type="submit" class="btn btn-success">Save Changes</button>
                                </div>
                            </form>
                        </div>
                    </c:if>

                    <div class="card" style="margin-bottom: 1.5rem;">
                        <h3>Add New Service Listing</h3>
                        <div class="subtab-strip mt-4">
                            <button type="button" class="tab-btn active listing-form-toggle" data-target="form-hotel">🏨 Add Hotel</button>
                            <button type="button" class="tab-btn listing-form-toggle" data-target="form-flight">✈️ Add Flight</button>
                            <button type="button" class="tab-btn listing-form-toggle" data-target="form-car">🚗 Add Rental Car</button>
                        </div>

                        <!-- Hotel Form -->
                        <form action="${pageContext.request.contextPath}/agent/add-hotel" method="post" class="form-grid listing-create-form active" id="form-hotel">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <div class="form-group">
                                <input type="text" name="title" id="title" placeholder=" " required maxlength="150">
                                <label for="title">Hotel Title</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="city" id="city" placeholder=" " required maxlength="100">
                                <label for="city">City</label>
                            </div>
                            <div class="form-group">
                                <input type="number" step="0.01" name="price" id="price" placeholder=" " required min="1">
                                <label for="price">Price per Night (₹)</label>
                            </div>
                            <div class="form-group">
                                <input type="number" name="rooms" id="rooms" placeholder=" " required min="1" max="10000">
                                <label for="rooms">Rooms Available</label>
                            </div>
                            <div style="grid-column: 1 / -1;">
                                <button type="submit" class="btn btn-primary">Submit Hotel Listing</button>
                            </div>
                        </form>

                        <!-- Flight Form -->
                        <form action="${pageContext.request.contextPath}/agent/add-flight" method="post" class="form-grid listing-create-form" id="form-flight">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <div class="form-group">
                                <input type="text" name="airlineName" id="airlineName" placeholder=" " required maxlength="100">
                                <label for="airlineName">Airline Name (e.g., IndiGo)</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="flightNumber" id="flightNumber" placeholder=" " required maxlength="30">
                                <label for="flightNumber">Flight Number (e.g., 6E-204)</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="origin" id="origin" placeholder=" " required maxlength="100">
                                <label for="origin">Origin City</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="destination" id="destination" placeholder=" " required maxlength="100">
                                <label for="destination">Destination City</label>
                            </div>
                            <div class="form-group">
                                <input type="datetime-local" name="departureTime" id="departureTime" required>
                                <label for="departureTime">Departure Date &amp; Time</label>
                            </div>
                            <div class="form-group">
                                <input type="datetime-local" name="arrivalTime" id="arrivalTime" required>
                                <label for="arrivalTime">Arrival Date &amp; Time</label>
                            </div>
                            <div class="form-group">
                                <input type="number" step="0.01" name="price" id="flightPrice" placeholder=" " required min="1">
                                <label for="flightPrice">Ticket Price (₹ INR)</label>
                            </div>
                            <div class="form-group">
                                <input type="number" name="seats" id="seats" placeholder=" " required min="1" max="1000">
                                <label for="seats">Available Seats</label>
                            </div>
                            <div style="grid-column: 1 / -1;">
                                <button type="submit" class="btn btn-primary">Submit Flight Listing</button>
                            </div>
                        </form>

                        <!-- Rental Car Form -->
                        <form action="${pageContext.request.contextPath}/agent/add-car" method="post" class="form-grid listing-create-form" id="form-car">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <div class="form-group">
                                <input type="text" name="title" id="carTitle" placeholder=" " required maxlength="150">
                                <label for="carTitle">Car Model / Title</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="pickupCity" id="pickupCity" placeholder=" " required maxlength="100">
                                <label for="pickupCity">Pickup Location (City)</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="carType" id="carType" placeholder=" " required maxlength="100">
                                <label for="carType">Car Type (Sedan, SUV, etc.)</label>
                            </div>
                            <div class="form-group">
                                <input type="number" step="0.01" name="price" id="carPrice" placeholder=" " required min="1">
                                <label for="carPrice">Price per Day (₹ INR)</label>
                            </div>
                            <div class="form-group">
                                <input type="number" name="cars" id="cars" placeholder=" " required min="1" max="1000">
                                <label for="cars">Available Cars</label>
                            </div>
                            <div style="grid-column: 1 / -1;">
                                <button type="submit" class="btn btn-primary">Submit Rental Car</button>
                            </div>
                        </form>
                    </div>

                    <div class="card">
                        <h3>My Service Listings</h3>
                        <form action="${pageContext.request.contextPath}/agent/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="listings">
                            <div class="form-group">
                                <input type="text" name="lq" id="lq" placeholder=" " value="<c:out value='${filterLq}' />">
                                <label for="lq">Search title, city, route...</label>
                            </div>
                            <div class="form-group">
                                <select name="ltype" id="ltype">
                                    <option value="">All Service Types</option>
                                    <option value="HOTEL" ${filterLtype eq 'HOTEL' ? 'selected' : ''}>Hotels</option>
                                    <option value="FLIGHT" ${filterLtype eq 'FLIGHT' ? 'selected' : ''}>Flights</option>
                                    <option value="CAR" ${filterLtype eq 'CAR' ? 'selected' : ''}>Rental Cars</option>
                                </select>
                                <label for="ltype">Service Type</label>
                            </div>
                            <div class="form-group">
                                <select name="lstatus" id="lstatus">
                                    <option value="">All Statuses</option>
                                    <option value="APPROVED" ${filterLstatus eq 'APPROVED' ? 'selected' : ''}>Approved</option>
                                    <option value="PENDING" ${filterLstatus eq 'PENDING' ? 'selected' : ''}>Pending</option>
                                    <option value="REJECTED" ${filterLstatus eq 'REJECTED' ? 'selected' : ''}>Rejected</option>
                                </select>
                                <label for="lstatus">Status</label>
                            </div>
                            <div style="display:flex; gap:0.5rem;">
                                <button type="submit" class="btn btn-primary">Filter</button>
                                <a href="${pageContext.request.contextPath}/agent/dashboard?section=listings" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Title</th>
                                        <th>Type</th>
                                        <th>Details</th>
                                        <th>Price</th>
                                        <th>Availability</th>
                                        <th>Status</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="listing" items="${listings}">
                                        <tr>
                                            <td>#<c:out value="${listing.id}" /></td>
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
                                                            <c:out value="${listing.formattedDepartureTime}" />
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
                                                <span class="badge badge-${listing.status.name().toLowerCase()}"><c:out value="${listing.status}" /></span>
                                            </td>
                                            <td>
                                                <a href="${pageContext.request.contextPath}/agent/dashboard?section=listings&editListingId=${listing.id}"
                                                   class="btn btn-sm btn-primary">Edit</a>
                                                <form action="${pageContext.request.contextPath}/agent/listings/manage" method="post" style="display:inline;"
                                                      onsubmit="return confirm('Delete this listing? Associated bookings will also be removed.');">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="delete">
                                                    <input type="hidden" name="listingId" value="<c:out value='${listing.id}' />">
                                                    <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                                </form>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty listings}">
                                        <tr><td colspan="8" class="text-muted" style="text-align:center;">No matching listings found.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 3. TRAVEL PACKAGES ==================== --%>
                <c:when test="${activeSection eq 'packages'}">
                    <div class="card" style="margin-bottom: 1.5rem;">
                        <div style="display:flex; justify-content:space-between; align-items:center;">
                            <h3>
                                <c:choose>
                                    <c:when test="${editingPackage != null}">Edit Travel Package: <c:out value="${editingPackage.name}" /></c:when>
                                    <c:otherwise>Create Travel Package</c:otherwise>
                                </c:choose>
                            </h3>
                            <c:if test="${editingPackage != null}">
                                <a href="${pageContext.request.contextPath}/agent/dashboard?section=packages" class="btn btn-sm btn-secondary">Cancel Edit</a>
                            </c:if>
                        </div>

                        <form action="${pageContext.request.contextPath}/agent/packages" method="post" class="form-grid mt-4">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <c:choose>
                                <c:when test="${editingPackage != null}">
                                    <input type="hidden" name="action" value="update">
                                    <input type="hidden" name="packageId" value="<c:out value='${editingPackage.id}' />">
                                </c:when>
                                <c:otherwise>
                                    <input type="hidden" name="action" value="create">
                                </c:otherwise>
                            </c:choose>

                            <div class="form-group">
                                <input type="text" name="name" id="pkg-name" placeholder=" " required maxlength="150"
                                       value="<c:out value='${editingPackage != null ? editingPackage.name : ""}' />">
                                <label for="pkg-name">Package Name</label>
                            </div>
                            <div class="form-group">
                                <input type="text" name="destination" id="pkg-dest" placeholder=" " required maxlength="120"
                                       value="<c:out value='${editingPackage != null ? editingPackage.destination : ""}' />">
                                <label for="pkg-dest">Destination</label>
                            </div>
                            <div class="form-group">
                                <input type="number" min="1" max="90" name="durationDays" id="pkg-days" placeholder=" " required
                                       value="<c:out value='${editingPackage != null ? editingPackage.durationDays : 3}' />">
                                <label for="pkg-days">Duration (Days)</label>
                            </div>
                            <div class="form-group">
                                <input type="number" step="0.01" min="1" name="price" id="pkg-price" placeholder=" " required
                                       value="<c:out value='${editingPackage != null ? editingPackage.price : ""}' />">
                                <label for="pkg-price">Package Price (₹ INR)</label>
                            </div>
                            <div class="form-group" style="grid-column: 1 / -1;">
                                <input type="text" name="description" id="pkg-desc" placeholder=" " required maxlength="600"
                                       value="<c:out value='${editingPackage != null ? editingPackage.description : ""}' />">
                                <label for="pkg-desc">Package Highlights &amp; Description</label>
                            </div>

                            <div style="grid-column: 1 / -1;">
                                <label style="font-weight:700; color:var(--navy); display:block; margin-bottom:0.35rem;">Include Your Travel Listings (Hotels, Flights, Cars):</label>
                                <div class="checkbox-grid">
                                    <c:forEach var="al" items="${allAgentListings}">
                                        <label class="checkbox-pill">
                                            <input type="checkbox" name="listingIds" value="<c:out value='${al.id}' />"
                                                   <c:if test="${editingPackage != null && editingPackage.includedListingIds.contains(al.id)}">checked</c:if>>
                                            <span>
                                                <span class="badge badge-${al.typeLabel.toLowerCase()}"><c:out value="${al.typeLabel}" /></span>
                                                <c:out value="${al.title}" />
                                            </span>
                                        </label>
                                    </c:forEach>
                                </div>
                            </div>

                            <div style="grid-column: 1 / -1; display:flex; align-items:center; gap:1rem; flex-wrap:wrap;">
                                <label class="checkbox-pill">
                                    <input type="checkbox" name="active" value="true"
                                           <c:if test="${editingPackage == null || editingPackage.active}">checked</c:if>>
                                    <span>Active Package</span>
                                </label>
                                <button type="submit" class="btn btn-primary">
                                    <c:choose>
                                        <c:when test="${editingPackage != null}">Save Package Changes</c:when>
                                        <c:otherwise>Create Travel Package</c:otherwise>
                                    </c:choose>
                                </button>
                            </div>
                        </form>
                    </div>

                    <div class="card">
                        <h3>My Travel Packages</h3>
                        <form action="${pageContext.request.contextPath}/agent/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="packages">
                            <div class="form-group">
                                <input type="text" name="pq" id="pq" placeholder=" " value="<c:out value='${filterPq}' />">
                                <label for="pq">Search package or destination...</label>
                            </div>
                            <div class="form-group">
                                <select name="pactive" id="pactive">
                                    <option value="">All Packages</option>
                                    <option value="true" ${filterPactive eq 'true' ? 'selected' : ''}>Active Only</option>
                                    <option value="false" ${filterPactive eq 'false' ? 'selected' : ''}>Inactive Only</option>
                                </select>
                                <label for="pactive">Visibility</label>
                            </div>
                            <div style="display:flex; gap:0.5rem;">
                                <button type="submit" class="btn btn-primary">Filter</button>
                                <a href="${pageContext.request.contextPath}/agent/dashboard?section=packages" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="itinerary-cards-grid mt-4">
                            <c:forEach var="pkg" items="${packages}">
                                <div class="itinerary-summary-card">
                                    <div class="itinerary-card-top">
                                        <div>
                                            <h4><c:out value="${pkg.name}" /></h4>
                                            <small class="text-muted">📍 <c:out value="${pkg.destination}" /> • <c:out value="${pkg.durationDays}" /> Days</small>
                                        </div>
                                        <span class="badge ${pkg.active ? 'badge-approved' : 'badge-rejected'}">
                                            <c:out value="${pkg.active ? 'ACTIVE' : 'INACTIVE'}" />
                                        </span>
                                    </div>
                                    <p style="font-size:0.9rem; margin:0.5rem 0;"><c:out value="${pkg.description}" /></p>
                                    <p style="font-size:1.15rem; font-weight:800; color:var(--navy);">
                                        ₹<fmt:formatNumber value="${pkg.price}" minFractionDigits="2" maxFractionDigits="2" />
                                    </p>
                                    <c:if test="${not empty pkg.includedListings}">
                                        <div style="display:flex; flex-wrap:wrap; gap:0.35rem; margin-top:0.5rem;">
                                            <c:forEach var="inc" items="${pkg.includedListings}">
                                                <span class="timeline-booking-tag">
                                                    <c:out value="${inc.typeLabel}" />: <c:out value="${inc.title}" />
                                                </span>
                                            </c:forEach>
                                        </div>
                                    </c:if>
                                    <div class="itinerary-actions">
                                        <a href="${pageContext.request.contextPath}/agent/dashboard?section=packages&editPackageId=${pkg.id}"
                                           class="btn btn-sm btn-primary">Edit</a>
                                        <form action="${pageContext.request.contextPath}/agent/packages" method="post" style="display:inline;"
                                              onsubmit="return confirm('Delete this travel package?');">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="action" value="delete">
                                            <input type="hidden" name="packageId" value="<c:out value='${pkg.id}' />">
                                            <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                        </form>
                                    </div>
                                </div>
                            </c:forEach>
                        </div>
                        <c:if test="${empty packages}">
                            <div class="empty-state mt-4">
                                <div class="empty-state-icon">🎁</div>
                                <h3>No travel packages match your filter</h3>
                                <p>Create a curated bundle above or reset filters to view all packages.</p>
                            </div>
                        </c:if>
                    </div>
                </c:when>

                <%-- ==================== 4. SERVICE BOOKINGS ==================== --%>
                <c:when test="${activeSection eq 'bookings'}">
                    <div class="card">
                        <h3>Bookings for My Services</h3>
                        <form action="${pageContext.request.contextPath}/agent/dashboard" method="get" class="filter-bar">
                            <input type="hidden" name="section" value="bookings">
                            <div class="form-group">
                                <input type="text" name="bq" id="bq" placeholder=" " value="<c:out value='${filterBq}' />">
                                <label for="bq">Search traveler, email, listing, ID...</label>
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
                                <a href="${pageContext.request.contextPath}/agent/dashboard?section=bookings" class="btn btn-secondary">Reset</a>
                            </div>
                        </form>

                        <div class="table-responsive">
                            <table>
                                <thead>
                                    <tr>
                                        <th>Booking ID</th>
                                        <th>Traveler</th>
                                        <th>Service</th>
                                        <th>Dates</th>
                                        <th>Total Price</th>
                                        <th>Booked At</th>
                                        <th>Status</th>
                                        <th>Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="bv" items="${agentBookings}">
                                        <tr>
                                            <td>#<c:out value="${bv.bookingId}" /></td>
                                            <td>
                                                <strong><c:out value="${bv.travelerName}" /></strong><br>
                                                <small class="text-muted"><c:out value="${bv.travelerEmail}" /></small>
                                            </td>
                                            <td>
                                                <span class="badge badge-${bv.listingType.name().toLowerCase()}"><c:out value="${bv.listingType}" /></span>
                                                <c:out value="${bv.listingTitle}" />
                                            </td>
                                            <td><c:out value="${bv.startDate}" /> → <c:out value="${bv.endDate}" /></td>
                                            <td>₹<fmt:formatNumber value="${bv.totalPrice}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                            <td><small class="text-muted"><c:out value="${bv.formattedBookedAt}" /></small></td>
                                            <td>
                                                <span class="badge badge-${bv.status.name().toLowerCase()}"><c:out value="${bv.status}" /></span>
                                            </td>
                                            <td>
                                                <c:if test="${bv.status.name() eq 'PENDING'}">
                                                    <form action="${pageContext.request.contextPath}/agent/bookings/manage" method="post" style="display:inline;">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="bookingId" value="<c:out value='${bv.bookingId}' />">
                                                        <input type="hidden" name="action" value="CONFIRM">
                                                        <button type="submit" class="btn btn-sm btn-success">Confirm</button>
                                                    </form>
                                                </c:if>
                                                <c:if test="${bv.status.name() ne 'CANCELLED'}">
                                                    <form action="${pageContext.request.contextPath}/agent/bookings/manage" method="post" style="display:inline;"
                                                          onsubmit="return confirm('Cancel this booking?');">
                                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                        <input type="hidden" name="bookingId" value="<c:out value='${bv.bookingId}' />">
                                                        <input type="hidden" name="action" value="CANCEL">
                                                        <button type="submit" class="btn btn-sm btn-danger">Cancel</button>
                                                    </form>
                                                </c:if>
                                                <c:if test="${bv.status.name() eq 'CANCELLED'}">
                                                    <span class="text-muted">Cancelled</span>
                                                </c:if>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty agentBookings}">
                                        <tr><td colspan="8" class="text-muted" style="text-align:center;">No bookings match your search.</td></tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </c:when>

                <%-- ==================== 5. TRAVELLER ENQUIRIES / MESSAGING ==================== --%>
                <c:when test="${activeSection eq 'messages'}">
                    <jsp:include page="/WEB-INF/jsp/fragments/chat-panel.jsp" />
                </c:when>
            </c:choose>
        </main>
    </div>

    <script>
        // Toggle between Hotel, Flight, and Rental Car creation forms in the agent listings view
        document.querySelectorAll('.listing-form-toggle').forEach(btn => {
            btn.addEventListener('click', () => {
                document.querySelectorAll('.listing-form-toggle').forEach(b => b.classList.remove('active'));
                btn.classList.add('active');
                const target = btn.getAttribute('data-target');
                document.querySelectorAll('.listing-create-form').forEach(f => {
                    f.classList.toggle('active', f.id === target);
                });
            });
        });
    </script>
    <script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
