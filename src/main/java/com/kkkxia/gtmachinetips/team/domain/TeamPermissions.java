package com.kkkxia.gtmachinetips.team.domain;

import java.util.Objects;
import java.util.UUID;

/** Effective permissions for one player in one team, independent of client view/edit mode. */
public record TeamPermissions(UUID playerId, boolean member, boolean owner, boolean editAllowed, boolean inviteAllowed,
    boolean manageAllowed) {

    public TeamPermissions {
        Objects.requireNonNull(playerId, "playerId");
    }

    public static TeamPermissions none(UUID playerId) {
        return new TeamPermissions(playerId, false, false, false, false, false);
    }

    public boolean viewAllowed() {
        return member;
    }
}
