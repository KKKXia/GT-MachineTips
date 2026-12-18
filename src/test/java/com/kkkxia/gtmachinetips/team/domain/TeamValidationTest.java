package com.kkkxia.gtmachinetips.team.domain;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.Test;

public class TeamValidationTest {

    private static final long NOW = 1_000L;

    @Test
    public void validTeamsHaveNoErrors() {
        assertTrue(
            TeamValidation.validate(Team.createPersonal(UUID.randomUUID(), "My Team", NOW))
                .isEmpty());
        Team multi = Team.createMulti(UUID.randomUUID(), "Factory Team", NOW)
            .withNewMember(UUID.randomUUID(), NOW + 1L);
        assertTrue(
            TeamValidation.validate(multi, 2)
                .isEmpty());
        assertTrue(
            TeamValidation
                .validateInvitation(TeamInvitation.create(multi, multi.ownerId(), UUID.randomUUID(), NOW, NOW + 1000L))
                .isEmpty());
    }

    @Test
    public void rejectsInvalidNamesTimesAndRevision() {
        UUID owner = UUID.randomUUID();
        Team emptyName = new Team(
            UUID.randomUUID(),
            "",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner)),
            NOW,
            NOW,
            1L);
        assertTrue(
            TeamValidation.validate(emptyName)
                .contains("team.name.empty"));

        String longName = "x".repeat(TeamValidation.MAX_TEAM_NAME + 1);
        Team tooLong = new Team(
            UUID.randomUUID(),
            longName,
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner)),
            NOW,
            NOW,
            1L);
        assertTrue(
            TeamValidation.validate(tooLong)
                .contains("team.name.too_long"));

        Team badTimes = new Team(
            UUID.randomUUID(),
            "Factory Team",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner)),
            NOW,
            NOW - 1L,
            1L);
        assertTrue(
            TeamValidation.validate(badTimes)
                .contains("team.time.invalid"));

        Team badRevision = new Team(
            UUID.randomUUID(),
            "Factory Team",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner)),
            NOW,
            NOW,
            0L);
        assertTrue(
            TeamValidation.validate(badRevision)
                .contains("team.revision.invalid"));
    }

    @Test
    public void rejectsMissingOwnerDuplicateMembersAndExtraPersonalMembers() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Team missingOwner = new Team(
            UUID.randomUUID(),
            "Factory Team",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.readOnly(other)),
            NOW,
            NOW,
            1L);
        assertTrue(
            TeamValidation.validate(missingOwner)
                .contains("team.owner.missing"));

        Team duplicate = new Team(
            UUID.randomUUID(),
            "Factory Team",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner), TeamMember.readOnly(owner)),
            NOW,
            NOW,
            1L);
        assertTrue(
            TeamValidation.validate(duplicate)
                .contains("team.member.duplicate"));

        Team personalWithExtra = new Team(
            UUID.randomUUID(),
            "My Team",
            TeamType.PERSONAL,
            owner,
            List.of(TeamMember.fullAccess(owner), TeamMember.readOnly(other)),
            NOW,
            NOW,
            1L);
        assertTrue(
            TeamValidation.validate(personalWithExtra)
                .contains("team.personal.members"));

        Team personalWithoutOwner = new Team(
            UUID.randomUUID(),
            "My Team",
            TeamType.PERSONAL,
            owner,
            List.of(TeamMember.readOnly(other)),
            NOW,
            NOW,
            1L);
        assertTrue(
            TeamValidation.validate(personalWithoutOwner)
                .contains("team.owner.missing"));
        assertTrue(
            TeamValidation.validate(personalWithoutOwner)
                .contains("team.personal.members"));
    }

    @Test
    public void enforcesConfiguredMemberLimit() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Team team = new Team(
            UUID.randomUUID(),
            "Factory Team",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner), TeamMember.readOnly(member)),
            NOW,
            NOW,
            1L);

        assertTrue(
            TeamValidation.validate(team, 2)
                .isEmpty());
        assertTrue(
            TeamValidation.validate(team, 1)
                .contains("team.members.too_many"));
    }

    @Test
    public void validatesInvitationShape() {
        UUID player = UUID.randomUUID();
        TeamInvitation selfInvite = new TeamInvitation(
            UUID.randomUUID(),
            UUID.randomUUID(),
            player,
            player,
            TeamInvitationState.PENDING,
            NOW,
            NOW + 1000L);
        assertTrue(
            TeamValidation.validateInvitation(selfInvite)
                .contains("team.invitation.self"));

        TeamInvitation badTime = new TeamInvitation(
            UUID.randomUUID(),
            UUID.randomUUID(),
            player,
            UUID.randomUUID(),
            TeamInvitationState.PENDING,
            NOW,
            NOW);
        assertTrue(
            TeamValidation.validateInvitation(badTime)
                .contains("team.invitation.time.invalid"));
        assertTrue(
            TeamValidation.validateInvitation(null)
                .contains("team.invitation.null"));
    }

    @Test
    public void validationExceptionsCarryStableCodes() {
        UUID owner = UUID.randomUUID();
        Team invalid = new Team(
            UUID.randomUUID(),
            "",
            TeamType.MULTI,
            owner,
            List.of(TeamMember.fullAccess(owner)),
            NOW,
            NOW,
            1L);
        TeamValidationException exception = assertThrows(
            TeamValidationException.class,
            () -> TeamValidation.validateOrThrow(invalid));
        assertTrue(
            exception.errors()
                .contains("team.name.empty"));

        TeamInvitation invitation = new TeamInvitation(
            UUID.randomUUID(),
            UUID.randomUUID(),
            owner,
            owner,
            TeamInvitationState.PENDING,
            NOW,
            NOW + 1000L);
        TeamValidationException invitationException = assertThrows(
            TeamValidationException.class,
            () -> TeamValidation.validateInvitationOrThrow(invitation));
        assertTrue(
            invitationException.errors()
                .contains("team.invitation.self"));
    }
}
