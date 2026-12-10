package com.travel.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class ItineraryTest {

    @Test
    public void testCostCalculationExcludesCancelledAndPreventsDoubleCounting() {
        LocalDate start = LocalDate.now().plusDays(5);
        LocalDate end = start.plusDays(2); // 3-day trip

        Itinerary itinerary = new Itinerary(1, 10, "Goa Escape", "Goa", start, end, 15000.00, LocalDateTime.now());

        Booking hotel = new Booking(101, 10, 1, BookingStatus.CONFIRMED, start, end, 6000.00, LocalDateTime.now());
        Booking duplicateHotelRef = new Booking(101, 10, 1, BookingStatus.CONFIRMED, start, end, 6000.00, LocalDateTime.now());
        Booking flight = new Booking(102, 10, 5, BookingStatus.CONFIRMED, start, start, 4500.00, LocalDateTime.now());
        Booking cancelledCar = new Booking(103, 10, 7, BookingStatus.CANCELLED, start, end, 3000.00, LocalDateTime.now());

        itinerary.setLinkedBookings(Arrays.asList(hotel, duplicateHotelRef, flight, cancelledCar));
        itinerary.setActivities(Arrays.asList(
            new ItineraryActivity(1, 1, 1, LocalTime.of(10, 0), "Baga Beach", "Water sports", 1200.00),
            new ItineraryActivity(2, 1, 2, LocalTime.of(18, 0), "Fort Aguada", "Sunset visit", 300.00)
        ));

        assertEquals(3, itinerary.getTotalDays());
        // Multi-day hotel booking appears on all 3 days in timeline, yet is counted once in cost
        assertEquals(3, itinerary.getBookingsByDay().size());
        assertEquals(2, itinerary.getBookingsByDay().get(1).size()); // hotel + flight on day 1
        assertEquals(1, itinerary.getBookingsByDay().get(2).size()); // hotel on day 2

        assertEquals(10500.00, itinerary.getBookingsCost(), 0.001);
        assertEquals(1500.00, itinerary.getActivitiesCost(), 0.001);
        assertEquals(12000.00, itinerary.getTotalEstimatedCost(), 0.001);
        assertEquals(3000.00, itinerary.getRemainingBudget(), 0.001);
        assertFalse(itinerary.isOverBudget());
    }
}
