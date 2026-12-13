package com.bx.ultimateDonutSmp2.menus;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuctionListingPayoutLineTest {

    @Test
    void buyersDoNotSeeTheSellerPayout() {
        List<String> template = List.of("", "&7Seller: &f{seller}", "&7Price: {price}", "&7You receive: {payout}", "");
        List<String> resolved = List.of("", "&7Seller: &fAlex", "&7Price: $500", "&7You receive: $475", "");

        assertEquals(
                List.of("", "&7Seller: &fAlex", "&7Price: $500", ""),
                AuctionHouseMenuSupport.withoutPayoutLines(template, resolved)
        );
    }

    @Test
    void aTemplateWithoutPayoutIsKeptWhole() {
        List<String> lines = List.of("&7Price: $500");
        assertEquals(lines, AuctionHouseMenuSupport.withoutPayoutLines(List.of("&7Price: {price}"), lines));
    }
}
