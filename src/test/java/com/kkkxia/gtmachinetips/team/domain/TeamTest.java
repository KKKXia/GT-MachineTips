package com.kkkxia.gtmachinetips.team.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.Test;

public class TeamTest {

    private static final long NOW = 1_000L;

    @Test
    public void personalTeamIsPermanentAndCannotInvite() {
        UUID owner = UUID.randomUUID();
        Team team = Team.createPersonal(owner, "Alice's Team", NOW);

        assertTrue(team.isPersonal());
        assertTrue(team.isMember(owner));
        assertTrue(team.canView(owner));
        assertTrue(team.canEdit(owner));
        assertTrue(team.canManage(owner));
        assertFalse(team.canInvite(owner));
        assertFalse(team.canLeave(owner));
        assertFalse(team.canDissolve(owner));
        assertFalse(team.canTransferOwnership(owner));
        UUID stranger = UUID.randomUUID();
        assertEquals(TeamPermissions.none(stranger), team.permissionsFor(stranger));
        assertTrue(
            TeamValidation.validate(team)
                .isEmpty());

        assertThrows(IllegalStateException.class, () -> team.withNewMember(UUID.randomUUID(), NOW + 1L));
        assertThrows(IllegalStateException.class, () -> team.withMember(TeamMember.readOnly(owner), NOW + 1L));
        assertThrows(IllegalStateException.class, () -> team.withoutMember(owner, NOW + 1L));
        assertThrows(IllegalStateException.class, () -> team.withMemberPermissions(owner, true, true, NOW + 1L));
        assertThrows(IllegalStateException.class, () -> team.withOwner(UUID.randomUUID(), NOW + 1L));
        assertEquals(1L, team.revision());
    }

    @Test
    public void newMultiTeamMembersAreReadOnlyByDefault() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW);
        Team joined = team.withNewMember(member, NOW + 1L);

        TeamMember entry = joined.findMember(member)
            .orElseThrow(AssertionError::new);
        assertFalse(entry.editAllowed());
        assertFalse(entry.inviteAllowed());

        TeamPermissions permissions = joined.permissionsFor(member);
        assertTrue(permissions.member());
        assertFalse(permissions.owner());
        assertFalse(permissions.editAllowed());
        assertFalse(permissions.inviteAllowed());
        assertFalse(permissions.manageAllowed());
        assertTrue(permissions.viewAllowed());

        TeamPermissions ownerPermissions = joined.permissionsFor(owner);
        assertTrue(ownerPermissions.owner());
        assertTrue(ownerPermissions.editAllowed());
        assertTrue(ownerPermissions.inviteAllowed());
        assertTrue(ownerPermissions.manageAllowed());

        assertTrue(joined.canLeave(member));
        assertFalse(joined.canLeave(owner));
        assertTrue(joined.canDissolve(owner));
        assertTrue(joined.canTransferOwnership(owner));
        assertEquals(2L, joined.revision());

        assertThrows(IllegalArgumentException.class, () -> joined.withNewMember(member, NOW + 2L));
        assertThrows(IllegalArgumentException.class, () -> joined.withMemberPermissions(owner, false, false, NOW + 2L));
        assertThrows(
            IllegalArgumentException.class,
            () -> joined.withMemberPermissions(UUID.randomUUID(), true, true, NOW + 2L));
    }

    @Test
    public void permissionsAreManagedByTheOwner() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW)
            .withNewMember(member, NOW + 1L);

        Team edited = team.withMemberPermissions(member, true, false, NOW + 2L);
        assertTrue(edited.canEdit(member));
        assertFalse(edited.canInvite(member));

        Team inviter = edited.withMemberPermissions(member, true, true, NOW + 3L);
        assertTrue(inviter.canEdit(member));
        assertTrue(inviter.canInvite(member));

        Team removed = inviter.withoutMember(member, NOW + 4L);
        assertFalse(removed.isMember(member));
        assertEquals(team.revision() + 3L, removed.revision());
        assertTrue(removed.withoutMember(member, NOW + 5L) == removed);
    }

    @Test
    public void ownershipTransferMakesNewOwnerAndKeepsOldOwnerAsMember() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW)
            .withNewMember(member, NOW + 1L);
        Team transferred = team.withOwner(member, NOW + 2L);

        assertTrue(transferred.isOwner(member));
        assertFalse(transferred.isOwner(owner));
        assertTrue(transferred.isMember(owner));
        assertTrue(
            transferred.permissionsFor(member)
                .manageAllowed());
        assertFalse(
            transferred.permissionsFor(owner)
                .manageAllowed());
        assertTrue(transferred.canLeave(owner));
        assertFalse(transferred.canLeave(member));
        assertEquals(3L, transferred.revision());

        assertThrows(IllegalArgumentException.class, () -> team.withOwner(UUID.randomUUID(), NOW + 2L));
        assertTrue(transferred.withOwner(member, NOW + 3L) == transferred);
    }

    @Test
    public void playerCanBelongToPersonalAndMultipleMultiPlayerTeams() {
        UUID player = UUID.randomUUID();
        Team personal = Team.createPersonal(player, "My Team", NOW);
        Team first = Team.createMulti(player, "First", NOW)
            .withNewMember(UUID.randomUUID(), NOW + 1L);
        Team second = Team.createMulti(UUID.randomUUID(), "Second", NOW)
            .withNewMember(player, NOW + 1L);

        assertTrue(personal.isMember(player));
        assertTrue(first.isMember(player));
        assertTrue(second.isMember(player));
        assertTrue(personal.isOwner(player));
        assertTrue(first.isOwner(player));
        assertFalse(second.isOwner(player));
        assertFalse(second.canEdit(player));
    }

    @Test
    public void renameIncrementsRevisionAndKeepsMembership() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Team team = Team.createMulti(owner, "Factory Team", NOW)
            .withNewMember(member, NOW + 1L);
        Team renamed = team.withName("Factory Team 2", NOW + 2L);

        assertEquals("Factory Team 2", renamed.name());
        assertEquals(team.members(), renamed.members());
        assertEquals(3L, renamed.revision());
        assertEquals(NOW, renamed.createdAt());
        assertEquals(NOW + 2L, renamed.updatedAt());
    }

    @Test
    public void timestampsAndRevisionCanBeRestoredByStorage() {
        Team team = Team.createMulti(UUID.randomUUID(), "Factory Team", NOW);
        Team restored = team.withTimestampsAndRevision(NOW, NOW + 5L, 9L);

        assertEquals(NOW, restored.createdAt());
        assertEquals(NOW + 5L, restored.updatedAt());
        assertEquals(9L, restored.revision());
        assertEquals(team.members(), restored.members());
        assertEquals(List.of(TeamType.MULTI), List.of(restored.type()));
    }
}
