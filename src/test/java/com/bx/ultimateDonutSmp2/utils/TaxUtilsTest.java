package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.models.Order;
import com.bx.ultimateDonutSmp2.models.OrderStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The tax on payments, auctions and orders (#452). */
class TaxUtilsTest {

    @Test
    void theTaxIsRoundedToCents() {
        assertEquals(2D, TaxUtils.of(100D, 2D));
        assertEquals(0.02D, TaxUtils.of(1D, 2D));
        assertEquals(0.5D, TaxUtils.of(19.99D, 2.5D));
        assertEquals(20_000_000_000D, TaxUtils.of(1_000_000_000_000D, 2D));
    }

    @Test
    void noAmountAndNoPercentageMeanNoTax() {
        assertEquals(0D, TaxUtils.of(100D, 0D));
        assertEquals(0D, TaxUtils.of(100D, -5D));
        assertEquals(0D, TaxUtils.of(-100D, 2D));
        assertEquals(0D, TaxUtils.of(Double.NaN, 2D));
        assertEquals(100D, TaxUtils.of(100D, 250D));
    }

    @Test
    void thePercentageHasNoNeedlessZeros() {
        assertEquals("2", TaxUtils.formatPercent(2D));
        assertEquals("2.5", TaxUtils.formatPercent(2.50D));
        assertEquals("0", TaxUtils.formatPercent(-1D));
        assertEquals("10", TaxUtils.formatPercent(10D));
    }

    @Test
    void anOrderThatEndsGivesTheUnusedTaxBack() {
        assertEquals(1020D, order(1000D, 2D).refund());
        assertEquals(255D, order(250D, 2D).refund());
        assertEquals(1000D, order(1000D, 0D).refund());
        assertEquals(0D, order(0D, 2D).refund());
    }

    @Test
    void theSellerGetsThePriceWithoutTheTax() {
        assertEquals(1D, listing(1.02D, 0.02D).sellerPayout());
        assertEquals(100D, listing(102D, 2D).sellerPayout());
        assertEquals(95D, listing(100D, 5D).sellerPayout());
    }

    private static Order order(double escrow, double taxPercent) {
        return new Order(1L, UUID.randomUUID(), "Owner", null, "ARROW", "ALL", OrderStatus.ACTIVE, 10, 0, 0,
                100D, 1000D, 0D, escrow, 0L, 0L, 0L, taxPercent);
    }

    private static AuctionListing listing(double price, double tax) {
        return new AuctionListing(1L, UUID.randomUUID(), "Seller", null, AuctionListing.Status.ACTIVE,
                price, tax, null, 0L, 0L, 0L, 0L, 0L);
    }
}
