package com.travel.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class CarListingTest {

    @Test
    public void testCalculateRentalDaysAndTotalPrice() {
        CarListing car = new CarListing(1, 2, "Maruti Swift Dzire", 1800.50, 5, ListingStatus.APPROVED, "Delhi", "Sedan");
        LocalDate pickup = LocalDate.now().plusDays(2);
        LocalDate ret = pickup.plusDays(3);

        assertEquals(3, car.calculateRentalDays(pickup, ret));
        assertEquals(5401.50, car.calculateTotalPrice(pickup, ret), 0.001);
        assertEquals(1800.50, car.calculateTotalPrice(pickup, pickup.plusDays(1)), 0.001);
    }

    @Test
    public void testCalculateTotalPriceRejectsInvalidDates() {
        CarListing car = new CarListing(1, 2, "Mahindra XUV700", 3400.00, 3, ListingStatus.APPROVED, "Mumbai", "SUV");
        LocalDate pickup = LocalDate.now().plusDays(2);

        assertThrows(IllegalArgumentException.class, () -> car.calculateTotalPrice(null, pickup));
        assertThrows(IllegalArgumentException.class, () -> car.calculateTotalPrice(pickup, null));
        assertThrows(IllegalArgumentException.class, () -> car.calculateTotalPrice(pickup, pickup));
        assertThrows(IllegalArgumentException.class, () -> car.calculateTotalPrice(pickup, pickup.minusDays(1)));
    }
}
