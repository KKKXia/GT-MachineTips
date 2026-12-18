package com.kkkxia.gtmachinetips.team.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import org.junit.Test;

public class TeamInvitationTest {

    private static final long NOW = 1_000L;
    private static final long EXPIRES = 2_000L;

    @Test
    public void ownerCanInviteAndInviteeJoinsAsReadOnlyAfterAcceptance() {
        UUID owner = UUID.randomUUID();
        UUID invitee = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW);

        TeamInvitation invitation = TeamInvitation.create(team, owner, invitee, NOW, EXPIRES);
        assertEquals(TeamInvitationState.PENDING, invitation.state());
        assertEquals(team.teamId(), invitation.teamId());
        assertTrue(invitation.canAcceptAt(NOW));
        assertFalse(invitation.isExpiredAt(NOW));

        TeamInvitation accepted = invitation.accept(NOW + 1L);
        assertEquals(TeamInvitationState.ACCEPTED, accepted.state());
        assertTrue(accepted.isTerminal());
        assertFalse(accepted.canAcceptAt(NOW + 1L));
        assertTrue(
            TeamValidation.validateInvitation(accepted)
                .isEmpty());

        Team joined = team.withNewMember(accepted.inviteeId(), NOW + 1L);
        TeamMember member = joined.findMember(invitee)
            .orElseThrow(AssertionError::new);
        assertFalse(member.editAllowed());
        assertFalse(member.inviteAllowed());
        assertFalse(joined.canEdit(invitee));
        assertFalse(joined.canInvite(invitee));
    }

    @Test
    public void memberWithInvitePermissionCanInvite() {
        UUID owner = UUID.randomUUID();
        UUID inviter = UUID.randomUUID();
        UUID invitee = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW)
            .withNewMember(inviter, NOW)
            .withMemberPermissions(inviter, false, true, NOW + 1L);

        TeamInvitation invitation = TeamInvitation.create(team, inviter, invitee, NOW + 2L, EXPIRES + 2L);
        assertEquals(inviter, invitation.inviterId());
        assertEquals(invitee, invitation.inviteeId());
    }

    @Test
    public void readOnlyMemberPersonalTeamAndNonMemberCannotInvite() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        UUID invitee = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW)
            .withNewMember(member, NOW);
        Team personal = Team.createPersonal(owner, "My Team", NOW);

        assertThrows(IllegalArgumentException.class, () -> TeamInvitation.create(team, member, invitee, NOW, EXPIRES));
        assertThrows(
            IllegalArgumentException.class,
            () -> TeamInvitation.create(team, UUID.randomUUID(), invitee, NOW, EXPIRES));
        assertThrows(
            IllegalArgumentException.class,
            () -> TeamInvitation.create(personal, owner, invitee, NOW, EXPIRES));
    }

    @Test
    public void existingMemberAndSelfInvitationAreRejected() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW)
            .withNewMember(member, NOW);

        assertThrows(IllegalArgumentException.class, () -> TeamInvitation.create(team, owner, member, NOW, EXPIRES));
        assertThrows(IllegalArgumentException.class, () -> TeamInvitation.create(team, owner, owner, NOW, EXPIRES));
    }

    @Test
    public void invitationLifetimeMustBePositive() {
        Team team = Team.createMulti(UUID.randomUUID(), "Factory Team", NOW);
        UUID inviter = team.ownerId();
        UUID invitee = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> TeamInvitation.create(team, inviter, invitee, NOW, NOW));
        assertThrows(
            IllegalArgumentException.class,
            () -> TeamInvitation.create(team, inviter, invitee, NOW, NOW - 1L));
        assertThrows(IllegalArgumentException.class, () -> TeamInvitation.create(team, inviter, invitee, -1L, EXPIRES));
    }

    @Test
    public void declineAndExpiryAreTerminal() {
        UUID owner = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW);
        TeamInvitation invitation = TeamInvitation.create(team, owner, UUID.randomUUID(), NOW, EXPIRES);

        TeamInvitation declined = invitation.decline(NOW + 1L);
        assertEquals(TeamInvitationState.DECLINED, declined.state());
        assertThrows(IllegalStateException.class, () -> declined.accept(NOW + 2L));
        assertThrows(IllegalStateException.class, () -> declined.decline(NOW + 2L));

        TeamInvitation expired = invitation.expire(EXPIRES);
        assertEquals(TeamInvitationState.EXPIRED, expired.state());
        assertTrue(expired.isTerminal());
        assertThrows(IllegalStateException.class, () -> expired.accept(EXPIRES));
        assertThrows(IllegalStateException.class, () -> expired.decline(EXPIRES));
        assertSame(expired, expired.expire(EXPIRES + 1L));
        assertSame(invitation, invitation.expire(EXPIRES - 1L));
    }

    @Test
    public void cannotAcceptOrDeclineAfterExpiration() {
        UUID owner = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW);
        TeamInvitation invitation = TeamInvitation.create(team, owner, UUID.randomUUID(), NOW, EXPIRES);

        assertTrue(invitation.isExpiredAt(EXPIRES));
        assertFalse(invitation.canAcceptAt(EXPIRES));
        assertThrows(IllegalStateException.class, () -> invitation.accept(EXPIRES));
        assertThrows(IllegalStateException.class, () -> invitation.decline(EXPIRES));
    }
}
