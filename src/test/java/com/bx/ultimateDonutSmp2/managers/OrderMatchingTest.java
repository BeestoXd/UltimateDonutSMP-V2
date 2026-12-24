package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.managers.OrderMatching.Offer;
import com.bx.ultimateDonutSmp2.managers.OrderMatching.Share;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderMatchingTest {

    private static List<Offer> offers() {
        return List.of(new Offer(1, 12D, 10), new Offer(2, 9D, 40), new Offer(3, 5D, 1000));
    }

    @Test
    void theOrderThatPaysMostIsFilledFirst() {
        assertEquals(List.of(new Share(1, 12D, 10), new Share(2, 9D, 6)),
                OrderMatching.split(offers(), 16, 5D));
    }

    @Test
    void anOrderThatPaysTheSameAsTheServerGetsNothing() {
        assertEquals(List.of(new Share(1, 12D, 10), new Share(2, 9D, 40)),
                OrderMatching.split(offers(), 64, 5D));
        assertEquals(List.of(), OrderMatching.split(offers(), 64, 12D));
    }

    @Test
    void theSecondStackOnlyFindsWhatTheFirstOneLeft() {
        List<Offer> offers = offers();
        OrderMatching.split(offers, 45, 5D);

        assertEquals(List.of(new Share(2, 9D, 5)), OrderMatching.split(offers, 64, 5D));
        assertEquals(List.of(), OrderMatching.split(offers, 64, 5D));
    }

    @Test
    void aDeliveryIsPaidPerItem() {
        OrderMatching.Delivery delivery = new OrderMatching.Delivery(7, 2.35D,
                List.of(new ItemStack(Material.DIRT, 64), new ItemStack(Material.DIRT, 3)));

        assertEquals(67, delivery.amount());
        assertEquals(157.45D, delivery.payout(), 0.0001D);
    }
}
