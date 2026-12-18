package com.kkkxia.gtmachinetips.team.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Server-side invariants for teams and invitations; codes are stable keys for localized feedback. */
public final class TeamValidation {

    public static final int MAX_TEAM_NAME = 64;

    private TeamValidation() {}

    public static void validateOrThrow(Team team) {
        List<String> errors = validate(team);
        if (!errors.isEmpty()) {
            throw new TeamValidationException(errors.get(0), errors);
        }
    }

    public static List<String> validate(Team team) {
        return validate(team, -1);
    }

    public static List<String> validate(Team team, int maxMembers) {
        List<String> errors = new ArrayList<>();
        if (team == null) {
            errors.add("team.null");
            return errors;
        }
        if (team.teamId() == null) {
            errors.add("team.id.null");
        }
        if (team.type() == null) {
            errors.add("team.type.null");
        }
        if (team.name() == null || team.name()
            .trim()
            .isEmpty()) {
            errors.add("team.name.empty");
        } else if (team.name()
            .length() > MAX_TEAM_NAME) {
                errors.add("team.name.too_long");
            }
        if (team.ownerId() == null) {
            errors.add("team.owner.null");
        }
        if (team.createdAt() < 0L || team.updatedAt() < 0L || team.updatedAt() < team.createdAt()) {
            errors.add("team.time.invalid");
        }
        if (team.revision() < 1L) {
            errors.add("team.revision.invalid");
        }
        if (maxMembers > 0 && team.members()
            .size() > maxMembers) {
            errors.add("team.members.too_many");
        }

        Set<UUID> seen = new HashSet<>();
        boolean ownerPresent = false;
        for (TeamMember member : team.members()) {
            if (member == null) {
                errors.add("team.member.null");
                continue;
            }
            if (member.playerId() == null) {
                errors.add("team.member.id.null");
                continue;
            }
            if (!seen.add(member.playerId())) {
                errors.add("team.member.duplicate");
            }
            if (team.ownerId() != null && team.ownerId()
                .equals(member.playerId())) {
                ownerPresent = true;
            }
        }
        if (team.ownerId() != null && !ownerPresent) {
            errors.add("team.owner.missing");
        }
        if (team.type() == TeamType.PERSONAL) {
            if (team.members()
                .size() != 1 || team.ownerId() == null
                || team.members()
                    .get(0)
                    .playerId() == null
                || !team.ownerId()
                    .equals(
                        team.members()
                            .get(0)
                            .playerId())) {
                errors.add("team.personal.members");
            }
        }
        return errors;
    }

    public static void validateInvitationOrThrow(TeamInvitation invitation) {
        List<String> errors = validateInvitation(invitation);
        if (!errors.isEmpty()) {
            throw new TeamValidationException(errors.get(0), errors);
        }
    }

    public static List<String> validateInvitation(TeamInvitation invitation) {
        List<String> errors = new ArrayList<>();
        if (invitation == null) {
            errors.add("team.invitation.null");
            return errors;
        }
        if (invitation.id() == null) {
            errors.add("team.invitation.id.null");
        }
        if (invitation.teamId() == null) {
            errors.add("team.invitation.team.null");
        }
        if (invitation.inviterId() == null || invitation.inviteeId() == null) {
            errors.add("team.invitation.player.null");
        } else if (invitation.inviterId()
            .equals(invitation.inviteeId())) {
                errors.add("team.invitation.self");
            }
        if (invitation.state() == null) {
            errors.add("team.invitation.state.null");
        }
        if (invitation.createdAt() < 0L || invitation.expiresAt() <= invitation.createdAt()) {
            errors.add("team.invitation.time.invalid");
        }
        return errors;
    }
}
