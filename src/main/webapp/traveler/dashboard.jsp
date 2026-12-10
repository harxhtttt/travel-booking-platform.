<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Traveler Workspace — Travel Booking Platform</title>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E%3Crect width='32' height='32' rx='8' fill='%23071525'/%3E%3Cpath d='M25 7L14 18M25 7L18 25L14 18L7 14L25 7Z' stroke='%2314B8A6' stroke-width='2.4' stroke-linecap='round' stroke-linejoin='round' fill='none'/%3E%3C/svg%3E">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
    <header class="navbar">
        <a href="${pageContext.request.contextPath}/traveler/dashboard" class="brand-mark">
            <span class="brand-icon" aria-hidden="true">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M22 2L11 13"/><path d="M22 2L15 22L11 13L2 9L22 2Z"/>
                </svg>
            </span>
            <span>VoyageLux <span class="brand-accent">Travel</span></span>
        </a>

        <div class="nav-actions">
            <span class="nav-user-pill">
                <span class="nav-avatar-dot"><c:out value="${not empty user.name ? user.name.substring(0, 1).toUpperCase() : 'T'}" /></span>
                <span><c:out value="${user.name}" /></span>
            </span>
            <form action="${pageContext.request.contextPath}/logout" method="post" style="display:inline;">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <button type="submit" class="btn btn-gold btn-sm">Logout</button>
            </form>
        </div>
    </header>

    <div class="container">
        <c:if test="${not empty sessionScope.success}">
            <div class="alert alert-success"><span>✓ <c:out value="${sessionScope.success}" /></span></div>
            <c:remove var="success" scope="session" />
        </c:if>
        <c:if test="${not empty sessionScope.error}">
            <div class="alert alert-danger"><span>⚠ <c:out value="${sessionScope.error}" /></span></div>
            <c:remove var="error" scope="session" />
        </c:if>

        <!-- Dynamic Travel Hero Banner -->
        <c:set var="heroPhoto" value="hotel-luxury.jpg" />
        <c:if test="${activeTab eq 'flights'}"><c:set var="heroPhoto" value="flight-horizon.jpg" /></c:if>
        <c:if test="${activeTab eq 'cars'}"><c:set var="heroPhoto" value="car-coastal.jpg" /></c:if>
        <c:if test="${activeTab eq 'itineraries' or activeTab eq 'messages'}"><c:set var="heroPhoto" value="login-hero.jpg" /></c:if>

        <section class="page-hero-strip">
            <img src="${pageContext.request.contextPath}/images/${heroPhoto}" alt="" class="page-hero-bg">
            <div>
                <span class="hero-eyebrow">✦ Traveler Workspace</span>
                <h1 style="font-size:clamp(1.5rem, 2.6vw, 2.15rem);">Welcome back, <c:out value="${user.name}" /></h1>
                <p>Explore verified hotels, direct flights, and coastal fleet rentals, organize timelines, and message agents live.</p>
            </div>
            <div style="display:flex; gap:0.85rem; flex-wrap:wrap;">
                <div style="background:rgba(7,21,37,0.68); border:1px solid rgba(255,255,255,0.22); border-radius:12px; padding:0.7rem 1.15rem; text-align:center; backdrop-filter:blur(8px);">
                    <div style="font-size:1.45rem; font-weight:800; color:var(--gold);" data-counter="${not empty myBookings ? myBookings.size() : 0}"><c:out value="${not empty myBookings ? myBookings.size() : 0}" /></div>
                    <small style="color:rgba(248,250,252,0.8); font-size:0.75rem;">Your Bookings</small>
                </div>
                <div style="background:rgba(7,21,37,0.68); border:1px solid rgba(255,255,255,0.22); border-radius:12px; padding:0.7rem 1.15rem; text-align:center; backdrop-filter:blur(8px);">
                    <div style="font-size:1.45rem; font-weight:800; color:var(--teal);" data-counter="${unreadMessageCount != null ? unreadMessageCount : 0}"><c:out value="${unreadMessageCount != null ? unreadMessageCount : 0}" /></div>
                    <small style="color:rgba(248,250,252,0.8); font-size:0.75rem;">Unread Replies</small>
                </div>
            </div>
        </section>

        <!-- Primary Navigation Tabs -->
        <nav class="tab-nav" aria-label="Traveler booking sections">
            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=hotels"
               class="tab-btn ${activeTab ne 'flights' and activeTab ne 'cars' and activeTab ne 'itineraries' and activeTab ne 'messages' ? 'active' : ''}">🏨 Hotels</a>
            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=flights"
               class="tab-btn ${activeTab eq 'flights' ? 'active' : ''}">✈️ Flights</a>
            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=cars"
               class="tab-btn ${activeTab eq 'cars' ? 'active' : ''}">🚗 Rental Cars</a>
            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=itineraries"
               class="tab-btn ${activeTab eq 'itineraries' ? 'active' : ''}">🗓️ Itineraries</a>
            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=messages"
               class="tab-btn ${activeTab eq 'messages' ? 'active' : ''}">
                💬 Messages
                <span class="unread-badge ${unreadMessageCount > 0 ? '' : 'hidden'}" id="nav-unread-badge">
                    <c:out value="${unreadMessageCount != null ? unreadMessageCount : 0}" />
                </span>
            </a>
        </nav>

        <c:choose>
            <%-- ==================== 1. FLIGHTS TAB ==================== --%>
            <c:when test="${activeTab eq 'flights'}">
                <div class="card" style="text-align: center; padding: 2rem 1.5rem;">
                    <h2 style="font-size: 1.85rem; margin-bottom: 0.4rem;">Book Domestic &amp; Direct Flights</h2>
                    <p class="text-muted" style="margin-bottom: 1.5rem;">Search approved flight schedules by origin, destination, and departure date.</p>

                    <form action="${pageContext.request.contextPath}/traveler/search" method="get" class="flight-search-grid">
                        <input type="hidden" name="type" value="FLIGHT">
                        <input type="hidden" name="tab" value="flights">
                        <div class="form-group">
                            <input type="text" name="origin" id="flight-origin" placeholder=" " value="<c:out value='${searchOrigin}' />" maxlength="100">
                            <label for="flight-origin">Origin (e.g., Delhi)</label>
                        </div>
                        <div class="form-group">
                            <input type="text" name="destination" id="flight-destination" placeholder=" " value="<c:out value='${searchDestination}' />" maxlength="100">
                            <label for="flight-destination">Destination (e.g., Mumbai)</label>
                        </div>
                        <div class="form-group">
                            <input type="date" name="departureDate" id="flight-date" value="<c:out value='${searchDepartureDate}' />">
                            <label for="flight-date">Departure Date</label>
                        </div>
                        <div>
                            <button type="submit" class="btn btn-primary w-100">🔍 Search Flights</button>
                        </div>
                    </form>
                </div>

                <c:if test="${not empty flightResults}">
                    <h3 class="mt-4">
                        <c:choose>
                            <c:when test="${flightSearchExecuted}">Matching Available Flights</c:when>
                            <c:otherwise>Upcoming Available Flights</c:otherwise>
                        </c:choose>
                    </h3>
                    <div class="results-grid mt-4">
                        <c:forEach var="flight" items="${flightResults}">
                            <div class="result-card">
                                <div class="card-visual-banner">
                                    <img src="${pageContext.request.contextPath}/images/flight-horizon.jpg" alt="<c:out value='${flight.airlineName}' />">
                                    <div class="banner-overlay">
                                        <h4><c:out value="${flight.airlineName}" /></h4>
                                        <span class="flight-number-pill"><c:out value="${flight.flightNumber}" /></span>
                                    </div>
                                </div>
                                <div class="result-body">
                                    <div>
                                        <div class="flight-route">
                                            <span><c:out value="${flight.origin}" /></span>
                                            <span class="flight-route-arrow">✈ ➔</span>
                                            <span><c:out value="${flight.destination}" /></span>
                                        </div>
                                        <div class="flight-timings">
                                            <p><strong>🛫 Departure:</strong> <c:out value="${flight.formattedDepartureTime}" /></p>
                                            <p><strong>🛬 Arrival:</strong> <c:out value="${flight.formattedArrivalTime}" /></p>
                                        </div>
                                        <div class="flight-price-row">
                                            <span class="flight-price">₹<fmt:formatNumber value="${flight.price}" minFractionDigits="2" maxFractionDigits="2" /></span>
                                            <span class="badge badge-flight">💺 <c:out value="${flight.availableCount}" /> Seats</span>
                                        </div>
                                    </div>
                                    <form action="${pageContext.request.contextPath}/traveler/book" method="post">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="listingId" value="<c:out value='${flight.id}' />">
                                        <button type="submit" class="btn btn-success w-100" ${flight.availableCount <= 0 ? 'disabled' : ''}>
                                            <c:choose>
                                                <c:when test="${flight.availableCount <= 0}">Sold Out</c:when>
                                                <c:otherwise>Book Flight Ticket →</c:otherwise>
                                            </c:choose>
                                        </button>
                                    </form>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </c:if>

                <c:if test="${empty flightResults}">
                    <div class="empty-state mt-4">
                        <div class="empty-state-icon">✈️</div>
                        <h3>No matching flights found</h3>
                        <p>Try clearing the departure date filter or searching a nearby hub city.</p>
                        <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=flights" class="btn btn-primary">View All Flights</a>
                    </div>
                </c:if>
            </c:when>

            <%-- ==================== 2. RENTAL CARS TAB ==================== --%>
            <c:when test="${activeTab eq 'cars'}">
                <div class="card" style="text-align: center; padding: 2rem 1.5rem;">
                    <h2 style="font-size: 1.85rem; margin-bottom: 0.4rem;">Reserve a Fleet Vehicle</h2>
                    <p class="text-muted" style="margin-bottom: 1.5rem;">Search available cars by pickup location and car type, then pick rental dates.</p>

                    <form action="${pageContext.request.contextPath}/traveler/search" method="get" class="flight-search-grid">
                        <input type="hidden" name="type" value="CAR">
                        <input type="hidden" name="tab" value="cars">
                        <div class="form-group">
                            <input type="text" name="pickupCity" id="car-city" placeholder=" " value="<c:out value='${searchPickupCity}' />" maxlength="100">
                            <label for="car-city">Pickup Location (e.g., Delhi)</label>
                        </div>
                        <div class="form-group">
                            <input type="text" name="carType" id="car-type" placeholder=" " value="<c:out value='${searchCarType}' />" maxlength="100">
                            <label for="car-type">Car Type (e.g., SUV, Sedan)</label>
                        </div>
                        <div>
                            <button type="submit" class="btn btn-primary w-100">🔍 Search Cars</button>
                        </div>
                    </form>
                </div>

                <c:if test="${not empty carResults}">
                    <h3 class="mt-4">
                        <c:choose>
                            <c:when test="${carSearchExecuted}">Matching Available Rental Cars</c:when>
                            <c:otherwise>Available Rental Fleet</c:otherwise>
                        </c:choose>
                    </h3>
                    <div class="results-grid mt-4">
                        <c:forEach var="car" items="${carResults}">
                            <div class="result-card">
                                <div class="card-visual-banner">
                                    <img src="${pageContext.request.contextPath}/images/car-coastal.jpg" alt="<c:out value='${car.title}' />">
                                    <div class="banner-overlay">
                                        <h4><c:out value="${car.title}" /></h4>
                                        <span class="flight-number-pill"><c:out value="${car.carType}" /></span>
                                    </div>
                                </div>
                                <div class="result-body">
                                    <div>
                                        <p><strong>📍 Pickup City:</strong> <c:out value="${car.pickupCity}" /></p>
                                        <div class="flight-price-row">
                                            <span class="flight-price">₹<fmt:formatNumber value="${car.price}" minFractionDigits="2" maxFractionDigits="2" /> <small class="text-muted" style="font-size:0.78rem;">/ day</small></span>
                                            <span class="badge badge-car">🔑 <c:out value="${car.availableCount}" /> Ready</span>
                                        </div>
                                    </div>

                                    <form action="${pageContext.request.contextPath}/traveler/book" method="post" class="car-booking-form" data-daily-price="<c:out value='${car.price}' />">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="listingId" value="<c:out value='${car.id}' />">
                                        <div class="date-pair-grid">
                                            <div class="form-group">
                                                <input type="date" name="pickupDate" id="pickupDate-${car.id}" class="car-pickup-date" required>
                                                <label for="pickupDate-${car.id}">Pickup Date</label>
                                            </div>
                                            <div class="form-group">
                                                <input type="date" name="returnDate" id="returnDate-${car.id}" class="car-return-date" required>
                                                <label for="returnDate-${car.id}">Return Date</label>
                                            </div>
                                        </div>
                                        <div class="rental-estimate">Select pickup and return dates to calculate total</div>
                                        <button type="submit" class="btn btn-success w-100" ${car.availableCount <= 0 ? 'disabled' : ''}>
                                            <c:choose>
                                                <c:when test="${car.availableCount <= 0}">Unavailable</c:when>
                                                <c:otherwise>Book Rental Car →</c:otherwise>
                                            </c:choose>
                                        </button>
                                    </form>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </c:if>

                <c:if test="${empty carResults}">
                    <div class="empty-state mt-4">
                        <div class="empty-state-icon">🚗</div>
                        <h3>No matching rental cars found</h3>
                        <p>Try searching a different pickup city or clearing the vehicle class filter.</p>
                        <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=cars" class="btn btn-primary">Show All Fleet</a>
                    </div>
                </c:if>
            </c:when>

            <%-- ==================== 3. CUSTOM ITINERARY PLANNER ==================== --%>
            <c:when test="${activeTab eq 'itineraries'}">
                <div class="card">
                    <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
                        <h3>
                            <c:choose>
                                <c:when test="${editingItinerary != null}">Edit Itinerary: <c:out value="${editingItinerary.name}" /></c:when>
                                <c:otherwise>Create Personalized Travel Itinerary</c:otherwise>
                            </c:choose>
                        </h3>
                        <c:if test="${editingItinerary != null}">
                            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=itineraries&itineraryId=${editingItinerary.id}" class="btn btn-sm btn-secondary">Cancel Edit</a>
                        </c:if>
                    </div>

                    <form action="${pageContext.request.contextPath}/traveler/itineraries" method="post" class="form-grid mt-4" id="itinerary-form">
                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                        <c:choose>
                            <c:when test="${editingItinerary != null}">
                                <input type="hidden" name="action" value="update">
                                <input type="hidden" name="itineraryId" value="<c:out value='${editingItinerary.id}' />">
                            </c:when>
                            <c:otherwise>
                                <input type="hidden" name="action" value="create">
                            </c:otherwise>
                        </c:choose>

                        <div class="form-group">
                            <input type="text" name="name" id="itinerary-name" placeholder=" " required maxlength="150"
                                   value="<c:out value='${editingItinerary != null ? editingItinerary.name : ""}' />">
                            <label for="itinerary-name">Trip Name (e.g., Goa Beach Getaway)</label>
                        </div>
                        <div class="form-group">
                            <input type="text" name="destination" id="itinerary-dest" placeholder=" " required maxlength="120"
                                   value="<c:out value='${editingItinerary != null ? editingItinerary.destination : ""}' />">
                            <label for="itinerary-dest">Destination (e.g., Goa)</label>
                        </div>
                        <div class="form-group">
                            <input type="date" name="startDate" id="itinerary-start" required
                                   value="<c:out value='${editingItinerary != null ? editingItinerary.startDate : ""}' />">
                            <label for="itinerary-start">Start Date</label>
                        </div>
                        <div class="form-group">
                            <input type="date" name="endDate" id="itinerary-end" required
                                   value="<c:out value='${editingItinerary != null ? editingItinerary.endDate : ""}' />">
                            <label for="itinerary-end">End Date</label>
                        </div>
                        <div class="form-group">
                            <input type="number" step="0.01" min="0" name="estimatedBudget" id="itinerary-budget" placeholder=" " required
                                   value="<c:out value='${editingItinerary != null ? editingItinerary.estimatedBudget : ""}' />">
                            <label for="itinerary-budget">Estimated Budget (₹ INR)</label>
                        </div>
                        <div style="grid-column: 1 / -1;">
                            <button type="submit" class="btn btn-primary">
                                <c:choose>
                                    <c:when test="${editingItinerary != null}">Save Itinerary Changes</c:when>
                                    <c:otherwise>+ Create Itinerary</c:otherwise>
                                </c:choose>
                            </button>
                        </div>
                    </form>
                </div>

                <div class="card mt-4">
                    <h3>Saved Itineraries</h3>
                    <c:choose>
                        <c:when test="${not empty itineraries}">
                            <div class="itinerary-cards-grid mt-4">
                                <c:forEach var="it" items="${itineraries}">
                                    <div class="itinerary-summary-card ${selectedItinerary != null && selectedItinerary.id == it.id ? 'selected' : ''}">
                                        <div class="itinerary-card-top">
                                            <div>
                                                <h4><c:out value="${it.name}" /></h4>
                                                <small class="text-muted">📍 <c:out value="${it.destination}" /></small>
                                            </div>
                                            <span class="badge badge-hotel"><c:out value="${it.totalDays}" /> Day(s)</span>
                                        </div>
                                        <p style="font-size: 0.88rem; margin-top: 0.45rem;">
                                            📅 <c:out value="${it.startDate}" /> → <c:out value="${it.endDate}" />
                                        </p>
                                        <p style="font-size: 0.9rem; margin-top: 0.35rem;">
                                            <strong>Est. Cost:</strong> ₹<fmt:formatNumber value="${it.totalEstimatedCost}" minFractionDigits="2" maxFractionDigits="2" />
                                            <span class="text-muted">/ Budget: ₹<fmt:formatNumber value="${it.estimatedBudget}" minFractionDigits="2" maxFractionDigits="2" /></span>
                                        </p>
                                        <div class="itinerary-actions">
                                            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=itineraries&itineraryId=${it.id}"
                                               class="btn btn-sm btn-primary">Open Timeline</a>
                                            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=itineraries&itineraryId=${it.id}&editId=${it.id}"
                                               class="btn btn-sm btn-secondary">Edit</a>
                                            <form action="${pageContext.request.contextPath}/traveler/itineraries" method="post" style="display:inline;"
                                                  onsubmit="return confirm('Delete this itinerary and its planned activities? Linked bookings will remain intact.');">
                                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                <input type="hidden" name="action" value="delete">
                                                <input type="hidden" name="itineraryId" value="<c:out value='${it.id}' />">
                                                <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                            </form>
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="empty-state mt-4">
                                <div class="empty-state-icon">🗓️</div>
                                <h3>No Saved Itineraries</h3>
                                <p>Create your first itinerary above to organize hotels, flights, rental cars, and day-wise activities.</p>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>

                <c:if test="${selectedItinerary != null}">
                    <div class="card mt-4">
                        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:0.75rem;">
                            <div>
                                <h3>🗓️ <c:out value="${selectedItinerary.name}" /> — <c:out value="${selectedItinerary.destination}" /></h3>
                                <p class="text-muted" style="font-size:0.9rem;">
                                    <c:out value="${selectedItinerary.startDate}" /> to <c:out value="${selectedItinerary.endDate}" /> (<c:out value="${selectedItinerary.totalDays}" /> days)
                                </p>
                            </div>
                            <span class="badge ${selectedItinerary.overBudget ? 'badge-rejected' : 'badge-approved'}">
                                <c:choose>
                                    <c:when test="${selectedItinerary.overBudget}">Over Budget</c:when>
                                    <c:otherwise>Within Budget</c:otherwise>
                                </c:choose>
                            </span>
                        </div>

                        <div class="cost-strip">
                            <div class="cost-chip">
                                <span>Linked Bookings</span>
                                <strong>₹<fmt:formatNumber value="${selectedItinerary.bookingsCost}" minFractionDigits="2" maxFractionDigits="2" /></strong>
                            </div>
                            <div class="cost-chip">
                                <span>Planned Activities</span>
                                <strong>₹<fmt:formatNumber value="${selectedItinerary.activitiesCost}" minFractionDigits="2" maxFractionDigits="2" /></strong>
                            </div>
                            <div class="cost-chip total">
                                <span>Total Estimated Cost</span>
                                <strong>₹<fmt:formatNumber value="${selectedItinerary.totalEstimatedCost}" minFractionDigits="2" maxFractionDigits="2" /></strong>
                            </div>
                            <div class="cost-chip ${selectedItinerary.overBudget ? 'over-budget' : ''}">
                                <span>
                                    <c:choose>
                                        <c:when test="${selectedItinerary.remainingBudget < 0}">Over Budget By</c:when>
                                        <c:otherwise>Remaining Budget</c:otherwise>
                                    </c:choose>
                                </span>
                                <strong>
                                    ₹<fmt:formatNumber value="${selectedItinerary.remainingBudget < 0 ? -selectedItinerary.remainingBudget : selectedItinerary.remainingBudget}" minFractionDigits="2" maxFractionDigits="2" />
                                </strong>
                            </div>
                        </div>

                        <div style="padding-top: 1rem; border-top: 1px solid #e2e8f0;">
                            <h4>Associated Bookings (Flights, Hotels &amp; Rental Cars)</h4>
                            <form action="${pageContext.request.contextPath}/traveler/itineraries" method="post" class="form-grid mt-4" style="align-items:center;">
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="linkBooking">
                                <input type="hidden" name="itineraryId" value="<c:out value='${selectedItinerary.id}' />">
                                <div class="form-group" style="margin-bottom:0;">
                                    <select name="bookingId" id="link-booking-select" required>
                                        <option value="">-- Select an active booking to associate --</option>
                                        <c:forEach var="ab" items="${activeBookings}">
                                            <c:if test="${not selectedItinerary.linkedBookingIds.contains(ab.id)}">
                                                <c:set var="abListing" value="${listingMap[ab.listingId]}" />
                                                <option value="<c:out value='${ab.id}' />">
                                                    #<c:out value="${ab.id}" /> [<c:out value="${abListing != null ? abListing.typeLabel : 'BOOKING'}" />] <c:out value="${listingTitles[ab.listingId]}" /> (<c:out value="${ab.startDate}" /> to <c:out value="${ab.endDate}" />) — ₹<fmt:formatNumber value="${ab.totalPrice}" minFractionDigits="2" maxFractionDigits="2" />
                                                </option>
                                            </c:if>
                                        </c:forEach>
                                    </select>
                                    <label for="link-booking-select">Existing Booking</label>
                                </div>
                                <div>
                                    <button type="submit" class="btn btn-success">+ Associate Booking</button>
                                </div>
                            </form>

                            <c:if test="${not empty selectedItinerary.linkedBookings}">
                                <div class="linked-bookings-list">
                                    <c:forEach var="lb" items="${selectedItinerary.linkedBookings}">
                                        <c:set var="lbListing" value="${listingMap[lb.listingId]}" />
                                        <div class="linked-booking-pill">
                                            <c:if test="${lbListing != null}">
                                                <span class="badge badge-${lbListing.typeLabel.toLowerCase()}"><c:out value="${lbListing.typeLabel}" /></span>
                                            </c:if>
                                            <span>
                                                <strong><c:out value="${listingTitles[lb.listingId]}" /></strong>
                                                (<c:out value="${lb.startDate}" /> → <c:out value="${lb.endDate}" />)
                                                • ₹<fmt:formatNumber value="${lb.totalPrice}" minFractionDigits="2" maxFractionDigits="2" />
                                                <c:if test="${lb.status.name() eq 'CANCELLED'}">
                                                    <em class="text-muted">[Cancelled - ₹0 counted]</em>
                                                </c:if>
                                            </span>
                                            <form action="${pageContext.request.contextPath}/traveler/itineraries" method="post" style="display:inline;">
                                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                <input type="hidden" name="action" value="unlinkBooking">
                                                <input type="hidden" name="itineraryId" value="<c:out value='${selectedItinerary.id}' />">
                                                <input type="hidden" name="bookingId" value="<c:out value='${lb.id}' />">
                                                <button type="submit" class="btn btn-sm btn-danger" title="Remove from itinerary">×</button>
                                            </form>
                                        </div>
                                    </c:forEach>
                                </div>
                            </c:if>
                        </div>

                        <div style="padding-top: 1.25rem; margin-top: 1.25rem; border-top: 1px solid #e2e8f0;">
                            <h4>Add Day-Wise Activity</h4>
                            <form action="${pageContext.request.contextPath}/traveler/itineraries" method="post" class="form-grid mt-4">
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="addActivity">
                                <input type="hidden" name="itineraryId" value="<c:out value='${selectedItinerary.id}' />">

                                <div class="form-group">
                                    <select name="dayNumber" id="activity-day" required>
                                        <c:forEach var="day" items="${selectedItinerary.dayList}">
                                            <option value="${day}">Day ${day} (${selectedItinerary.dayDateMap[day]})</option>
                                        </c:forEach>
                                    </select>
                                    <label for="activity-day">Trip Day</label>
                                </div>
                                <div class="form-group">
                                    <input type="time" name="activityTime" id="activity-time" required>
                                    <label for="activity-time">Time</label>
                                </div>
                                <div class="form-group">
                                    <input type="text" name="location" id="activity-location" placeholder=" " required maxlength="150">
                                    <label for="activity-location">Location</label>
                                </div>
                                <div class="form-group">
                                    <input type="number" step="0.01" min="0" name="estimatedExpense" id="activity-expense" placeholder=" " value="0" required>
                                    <label for="activity-expense">Estimated Expense (₹)</label>
                                </div>
                                <div class="form-group" style="grid-column: 1 / -1;">
                                    <input type="text" name="description" id="activity-desc" placeholder=" " required maxlength="500">
                                    <label for="activity-desc">Activity Description</label>
                                </div>
                                <div style="grid-column: 1 / -1;">
                                    <button type="submit" class="btn btn-primary">+ Add Activity</button>
                                </div>
                            </form>
                        </div>

                        <div style="padding-top: 1.25rem; margin-top: 1.25rem; border-top: 1px solid #e2e8f0;">
                            <h4>Day-Wise Timeline</h4>
                            <div class="timeline">
                                <c:forEach var="day" items="${selectedItinerary.dayList}">
                                    <div class="timeline-day">
                                        <div class="timeline-day-header">
                                            <span class="timeline-day-title">Day ${day} • <c:out value="${selectedItinerary.dayDateMap[day]}" /></span>
                                        </div>

                                        <c:set var="dayBookings" value="${selectedItinerary.bookingsByDay[day]}" />
                                        <c:if test="${not empty dayBookings}">
                                            <div class="timeline-booking-strip">
                                                <c:forEach var="db" items="${dayBookings}">
                                                    <c:set var="dbListing" value="${listingMap[db.listingId]}" />
                                                    <span class="timeline-booking-tag">
                                                        <strong><c:out value="${dbListing != null ? dbListing.typeLabel : 'BOOKING'}" />:</strong>
                                                        <c:out value="${listingTitles[db.listingId]}" />
                                                    </span>
                                                </c:forEach>
                                            </div>
                                        </c:if>

                                        <c:set var="dayActivities" value="${selectedItinerary.activitiesByDay[day]}" />
                                        <c:choose>
                                            <c:when test="${not empty dayActivities}">
                                                <c:forEach var="act" items="${dayActivities}">
                                                    <div class="timeline-activity">
                                                        <div>
                                                            <div class="timeline-activity-meta">
                                                                <span class="time-pill"><c:out value="${act.formattedTime}" /></span>
                                                                <strong>📍 <c:out value="${act.location}" /></strong>
                                                                <span class="text-muted">• ₹<fmt:formatNumber value="${act.estimatedExpense}" minFractionDigits="2" maxFractionDigits="2" /></span>
                                                            </div>
                                                            <p style="margin:0;"><c:out value="${act.description}" /></p>
                                                        </div>
                                                        <form action="${pageContext.request.contextPath}/traveler/itineraries" method="post" style="display:inline;">
                                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                            <input type="hidden" name="action" value="deleteActivity">
                                                            <input type="hidden" name="itineraryId" value="<c:out value='${selectedItinerary.id}' />">
                                                            <input type="hidden" name="activityId" value="<c:out value='${act.id}' />">
                                                            <button type="submit" class="btn btn-sm btn-danger">Remove</button>
                                                        </form>
                                                    </div>
                                                </c:forEach>
                                            </c:when>
                                            <c:otherwise>
                                                <div class="timeline-empty">No planned activities for Day ${day} yet.</div>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </c:forEach>
                            </div>
                        </div>
                    </div>
                </c:if>
            </c:when>

            <%-- ==================== 4. IN-APP MESSAGING ==================== --%>
            <c:when test="${activeTab eq 'messages'}">
                <jsp:include page="/WEB-INF/jsp/fragments/chat-panel.jsp" />
            </c:when>

            <%-- ==================== 5. HOTELS TAB (DEFAULT) ==================== --%>
            <c:otherwise>
                <div class="card" style="text-align: center; padding: 2rem 1.5rem;">
                    <h2 style="font-size: 1.85rem; margin-bottom: 0.4rem;">Where will you stay next?</h2>
                    <p class="text-muted" style="margin-bottom: 1.5rem;">Search approved boutique stays and calculate multi-night totals before booking.</p>

                    <form action="${pageContext.request.contextPath}/traveler/search" method="get" class="search-form">
                        <input type="hidden" name="type" value="HOTEL">
                        <div class="form-group">
                            <input type="text" name="q" id="q" placeholder=" " value="<c:out value='${searchQuery}' />" required maxlength="100">
                            <label for="q">Search city or hotel name...</label>
                        </div>
                        <button type="submit" class="btn btn-primary">🔍 Search Stays</button>
                    </form>
                </div>

                <c:set var="displayedHotels" value="${searchQuery != null ? searchResults : hotelResults}" />
                <c:if test="${not empty displayedHotels}">
                    <h3 class="mt-4">
                        <c:choose>
                            <c:when test="${searchQuery != null}">Search Results for "<c:out value="${searchQuery}" />"</c:when>
                            <c:otherwise>Available Approved Hotels</c:otherwise>
                        </c:choose>
                    </h3>
                    <div class="results-grid mt-4">
                        <c:forEach var="hotel" items="${displayedHotels}">
                            <div class="result-card">
                                <div class="card-visual-banner">
                                    <img src="${pageContext.request.contextPath}/images/hotel-luxury.jpg" alt="<c:out value='${hotel.title}' />">
                                    <div class="banner-overlay">
                                        <h4><c:out value="${hotel.title}" /></h4>
                                        <span class="flight-number-pill"><c:out value="${hotel.city}" /></span>
                                    </div>
                                </div>
                                <div class="result-body">
                                    <div>
                                        <p><strong>📍 City:</strong> <c:out value="${hotel.city}" /></p>
                                        <div class="flight-price-row">
                                            <span class="flight-price">₹<fmt:formatNumber value="${hotel.price}" minFractionDigits="2" maxFractionDigits="2" /> <small class="text-muted" style="font-size:0.78rem;">/ night</small></span>
                                            <span class="badge badge-hotel">🚪 <c:out value="${hotel.availableCount}" /> Rooms</span>
                                        </div>
                                    </div>

                                    <form action="${pageContext.request.contextPath}/traveler/book" method="post" class="hotel-booking-form" data-nightly-price="<c:out value='${hotel.price}' />">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="listingId" value="<c:out value='${hotel.id}' />">
                                        <div class="date-pair-grid">
                                            <div class="form-group">
                                                <input type="date" name="checkIn" id="checkIn-${hotel.id}" class="stay-start-date" required>
                                                <label for="checkIn-${hotel.id}">Check-in</label>
                                            </div>
                                            <div class="form-group">
                                                <input type="date" name="checkOut" id="checkOut-${hotel.id}" class="stay-end-date" required>
                                                <label for="checkOut-${hotel.id}">Check-out</label>
                                            </div>
                                        </div>
                                        <div class="rental-estimate">Select check-in and check-out dates</div>
                                        <button type="submit" class="btn btn-success w-100" ${hotel.availableCount <= 0 ? 'disabled' : ''}>
                                            <c:choose>
                                                <c:when test="${hotel.availableCount <= 0}">Sold Out</c:when>
                                                <c:otherwise>Book Now →</c:otherwise>
                                            </c:choose>
                                        </button>
                                    </form>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </c:if>

                <c:if test="${empty displayedHotels}">
                    <div class="empty-state mt-4">
                        <div class="empty-state-icon">🏨</div>
                        <h3>
                            <c:choose>
                                <c:when test="${searchQuery != null}">No hotels found matching "<c:out value="${searchQuery}" />"</c:when>
                                <c:otherwise>No approved hotels listed yet</c:otherwise>
                            </c:choose>
                        </h3>
                        <p>Try searching for a different city or hotel name.</p>
                        <c:if test="${searchQuery != null}">
                            <a href="${pageContext.request.contextPath}/traveler/dashboard?tab=hotels" class="btn btn-primary">Show All Approved Hotels</a>
                        </c:if>
                    </div>
                </c:if>
            </c:otherwise>
        </c:choose>

        <!-- My Bookings Section -->
        <div class="card" style="margin-top: 2.5rem;">
            <h3>My Bookings</h3>
            <div class="table-responsive">
                <table>
                    <thead>
                        <tr>
                            <th>Booking ID</th>
                            <th>Type</th>
                            <th>Listing &amp; Details</th>
                            <th>Start / Pickup</th>
                            <th>End / Return</th>
                            <th>Total Price</th>
                            <th>Status</th>
                            <th>Action</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="booking" items="${myBookings}">
                            <c:set var="bookedItem" value="${listingMap[booking.listingId]}" />
                            <tr>
                                <td>#<c:out value="${booking.id}" /></td>
                                <td>
                                    <c:if test="${bookedItem != null}">
                                        <span class="badge badge-${bookedItem.typeLabel.toLowerCase()}">
                                            <c:out value="${bookedItem.typeLabel}" />
                                        </span>
                                    </c:if>
                                </td>
                                <td>
                                    <strong><c:out value="${listingTitles[booking.listingId]}" /></strong>
                                    <c:if test="${bookedItem != null && bookedItem.typeLabel eq 'FLIGHT'}">
                                        <br>
                                        <small class="text-muted">
                                            <c:out value="${bookedItem.airlineName}" /> (<c:out value="${bookedItem.flightNumber}" />)
                                            • <c:out value="${bookedItem.origin}" /> → <c:out value="${bookedItem.destination}" />
                                        </small>
                                    </c:if>
                                    <c:if test="${bookedItem != null && bookedItem.typeLabel eq 'HOTEL'}">
                                        <br>
                                        <small class="text-muted">City: <c:out value="${bookedItem.city}" /></small>
                                    </c:if>
                                    <c:if test="${bookedItem != null && bookedItem.typeLabel eq 'CAR'}">
                                        <br>
                                        <small class="text-muted">
                                            <c:out value="${bookedItem.carType}" /> • Pickup: <c:out value="${bookedItem.pickupCity}" />
                                        </small>
                                    </c:if>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${bookedItem != null && bookedItem.typeLabel eq 'FLIGHT'}">
                                            <c:out value="${bookedItem.formattedDepartureTime}" />
                                        </c:when>
                                        <c:otherwise>
                                            <c:out value="${booking.startDate}" />
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${bookedItem != null && bookedItem.typeLabel eq 'FLIGHT'}">
                                            <c:out value="${bookedItem.formattedArrivalTime}" />
                                        </c:when>
                                        <c:otherwise>
                                            <c:out value="${booking.endDate}" />
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <strong>₹<fmt:formatNumber value="${booking.totalPrice}" minFractionDigits="2" maxFractionDigits="2" /></strong>
                                </td>
                                <td>
                                    <span class="badge badge-${booking.status.name().toLowerCase()}">
                                        <c:out value="${booking.status}" />
                                    </span>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${booking.status.name() ne 'CANCELLED'}">
                                            <form action="${pageContext.request.contextPath}/traveler/cancel" method="post" style="display:inline;" onsubmit="return confirm('Cancel this booking?');">
                                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                <input type="hidden" name="bookingId" value="<c:out value='${booking.id}' />">
                                                <input type="hidden" name="tab" value="<c:out value='${activeTab}' />">
                                                <button type="submit" class="btn btn-sm btn-danger">Cancel Booking</button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="text-muted">Cancelled</span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty myBookings}">
                            <tr>
                                <td colspan="8">
                                    <div class="empty-state" style="border:none; padding:2rem 1rem;">
                                        <div class="empty-state-icon">🧳</div>
                                        <h3>No Bookings Yet</h3>
                                        <p>Reserve a hotel, direct flight, or rental car above to see it tracked here.</p>
                                    </div>
                                </td>
                            </tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <script>
        (function () {
            // Set minimum selectable date to today for new bookings and itineraries
            const today = new Date().toISOString().split('T')[0];
            document.querySelectorAll('input[type="date"]').forEach(input => {
                if (input.id !== 'flight-date') {
                    input.min = today;
                }
            });

            // Live duration and INR total calculator shared across Hotel and Car booking forms
            function bindStayEstimator(formSelector, priceAttr, unitSingular, unitPlural, defaultHint, errorMsg) {
                document.querySelectorAll(formSelector).forEach(form => {
                    const unitPrice = parseFloat(form.getAttribute(priceAttr)) || 0;
                    const startInput = form.querySelector('.car-pickup-date, .stay-start-date');
                    const endInput = form.querySelector('.car-return-date, .stay-end-date');
                    const estimateBox = form.querySelector('.rental-estimate');
                    if (!startInput || !endInput || !estimateBox) return;

                    function updateEstimate() {
                        estimateBox.classList.remove('invalid');
                        if (!startInput.value || !endInput.value) {
                            estimateBox.textContent = defaultHint;
                            return;
                        }
                        const start = new Date(startInput.value + 'T00:00:00');
                        const end = new Date(endInput.value + 'T00:00:00');
                        const units = Math.round((end - start) / 86400000);
                        if (units <= 0) {
                            estimateBox.classList.add('invalid');
                            estimateBox.textContent = errorMsg;
                            return;
                        }
                        const total = (units * unitPrice).toFixed(2);
                        estimateBox.textContent = units + ' ' + (units > 1 ? unitPlural : unitSingular) +
                            ' × ₹' + unitPrice.toFixed(2) + ' = Total: ₹' + total;
                    }

                    startInput.addEventListener('change', () => {
                        if (startInput.value) {
                            const nextDay = new Date(startInput.value + 'T00:00:00');
                            nextDay.setDate(nextDay.getDate() + 1);
                            endInput.min = nextDay.toISOString().split('T')[0];
                        }
                        updateEstimate();
                    });
                    endInput.addEventListener('change', updateEstimate);
                    form.addEventListener('submit', e => {
                        updateEstimate();
                        if (estimateBox.classList.contains('invalid')) {
                            e.preventDefault();
                        }
                    });
                });
            }

            bindStayEstimator(
                '.car-booking-form',
                'data-daily-price',
                'day',
                'days',
                'Select pickup and return dates to calculate total',
                'Return date must be after pickup date.'
            );
            bindStayEstimator(
                '.hotel-booking-form',
                'data-nightly-price',
                'night',
                'nights',
                'Select check-in and check-out dates',
                'Check-out date must be after check-in date.'
            );
            const itineraryStart = document.getElementById('itinerary-start');
            const itineraryEnd = document.getElementById('itinerary-end');
            if (itineraryStart && itineraryEnd) {
                itineraryStart.addEventListener('change', () => {
                    if (itineraryStart.value) {
                        itineraryEnd.min = itineraryStart.value;
                    }
                });
            }
        })();
    </script>
    <script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
