package com.bx.ultimateDonutSmp2.models;

import java.util.UUID;

public record FollowEntry(
        UUID followerUuid,
        UUID followedUuid,
        String followedNameSnapshot,
        boolean transactionsEnabled,
        boolean messagesEnabled,
        boolean paymentsEnabled,
        boolean activityEnabled,
        boolean tpaAutoAcceptEnabled,
        boolean teleportRequestsEnabled,
        boolean paymentAlertsEnabled,
        long createdAt
) {}
