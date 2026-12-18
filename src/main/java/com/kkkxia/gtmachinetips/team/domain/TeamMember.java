package com.kkkxia.gtmachinetips.team.domain;

import java.util.Objects;
import java.util.UUID;

/** One player's membership in a team; the owner's effective access is defined by the team, not these flags. */
public record TeamMember(UUID playerId, boolean editAllowed, boolean inviteAllowed) {

    public TeamMember {
        Objects.requireNonNull(playerId, "playerId");
    }

    public static TeamMember readOnly(UUID playerId) {
        return new TeamMember(playerId, false, false);
    }

    public static TeamMember fullAccess(UUID playerId) {
        return new TeamMember(playerId, true, true);
    }

    public TeamMember withEditAllowed(boolean allowed) {
        return new TeamMember(playerId, allowed, inviteAllowed);
    }

    public TeamMember withInviteAllowed(boolean allowed) {
        return new TeamMember(playerId, editAllowed, allowed);
    }
}
