package com.kkkxia.gtmachinetips.team.domain;

import java.util.Objects;
import java.util.UUID;

/** An invitation to join a multi-player team; acceptance is only complete after the invitee joins. */
public record TeamInvitation(UUID id, UUID teamId, UUID inviterId, UUID inviteeId, TeamInvitationState state,
    long createdAt, long expiresAt) {

    public TeamInvitation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(teamId, "teamId");
        Objects.requireNonNull(inviterId, "inviterId");
        Objects.requireNonNull(inviteeId, "inviteeId");
        Objects.requireNonNull(state, "state");
    }

    public static TeamInvitation create(Team team, UUID inviterId, UUID inviteeId, long now, long expiresAt) {
        Objects.requireNonNull(team, "team");
        Objects.requireNonNull(inviterId, "inviterId");
        Objects.requireNonNull(inviteeId, "inviteeId");
        if (!team.permissionsFor(inviterId)
            .inviteAllowed()) {
            throw new IllegalArgumentException("inviter lacks invite permission");
        }
        if (team.isMember(inviteeId)) {
            throw new IllegalArgumentException("invitee is already a member");
        }
        if (inviterId.equals(inviteeId)) {
            throw new IllegalArgumentException("inviter cannot invite themselves");
        }
        if (now < 0L || expiresAt <= now) {
            throw new IllegalArgumentException("invalid invitation lifetime");
        }
        return new TeamInvitation(
            UUID.randomUUID(),
            team.teamId(),
            inviterId,
            inviteeId,
            TeamInvitationState.PENDING,
            now,
            expiresAt);
    }

    public boolean isPending() {
        return state == TeamInvitationState.PENDING;
    }

    public boolean isTerminal() {
        return state != TeamInvitationState.PENDING;
    }

    public boolean isExpiredAt(long now) {
        return state == TeamInvitationState.PENDING && now >= expiresAt;
    }

    public boolean canAcceptAt(long now) {
        return state == TeamInvitationState.PENDING && now < expiresAt;
    }

    public TeamInvitation accept(long now) {
        requirePending();
        if (now >= expiresAt) {
            throw new IllegalStateException("invitation has expired");
        }
        return withState(TeamInvitationState.ACCEPTED);
    }

    public TeamInvitation decline(long now) {
        requirePending();
        if (now >= expiresAt) {
            throw new IllegalStateException("invitation has expired");
        }
        return withState(TeamInvitationState.DECLINED);
    }

    public TeamInvitation expire(long now) {
        if (state == TeamInvitationState.PENDING && now >= expiresAt) {
            return withState(TeamInvitationState.EXPIRED);
        }
        return this;
    }

    private void requirePending() {
        if (state != TeamInvitationState.PENDING) {
            throw new IllegalStateException("invitation is not pending");
        }
    }

    private TeamInvitation withState(TeamInvitationState newState) {
        return new TeamInvitation(id, teamId, inviterId, inviteeId, newState, createdAt, expiresAt);
    }
}
