package com.kkkxia.gtmachinetips.team.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Authorization and collaboration unit. Membership is intentionally independent from the client's view/edit mode.
 * A player may hold a personal team and be a member of any number of multi-player teams.
 */
public record Team(UUID teamId, String name, TeamType type, UUID ownerId, List<TeamMember> members, long createdAt,
    long updatedAt, long revision) {

    public Team {
        Objects.requireNonNull(teamId, "teamId");
        name = Objects.toString(name, "");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(ownerId, "ownerId");
        members = members == null ? List.of() : List.copyOf(members);
    }

    public static Team createPersonal(UUID ownerId, String name, long now) {
        Objects.requireNonNull(ownerId, "ownerId");
        return new Team(
            UUID.randomUUID(),
            Objects.toString(name, ""),
            TeamType.PERSONAL,
            ownerId,
            List.of(new TeamMember(ownerId, true, false)),
            now,
            now,
            1L);
    }

    public static Team createMulti(UUID ownerId, String name, long now) {
        Objects.requireNonNull(ownerId, "ownerId");
        return new Team(
            UUID.randomUUID(),
            Objects.toString(name, ""),
            TeamType.MULTI,
            ownerId,
            List.of(TeamMember.fullAccess(ownerId)),
            now,
            now,
            1L);
    }

    public boolean isPersonal() {
        return type == TeamType.PERSONAL;
    }

    public boolean isOwner(UUID playerId) {
        return ownerId.equals(playerId);
    }

    public boolean isMember(UUID playerId) {
        return isOwner(playerId) || findMember(playerId).isPresent();
    }

    public Optional<TeamMember> findMember(UUID playerId) {
        if (playerId == null) return Optional.empty();
        for (TeamMember member : members) {
            if (member.playerId()
                .equals(playerId)) {
                return Optional.of(member);
            }
        }
        return Optional.empty();
    }

    public TeamPermissions permissionsFor(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        TeamMember member = findMember(playerId).orElse(null);
        boolean owner = isOwner(playerId);
        boolean memberFlag = owner || member != null;
        boolean edit = owner || (type == TeamType.MULTI && member != null && member.editAllowed());
        boolean invite = type == TeamType.MULTI && (owner || (member != null && member.inviteAllowed()));
        return new TeamPermissions(playerId, memberFlag, owner, edit, invite, owner);
    }

    public boolean canView(UUID playerId) {
        return permissionsFor(playerId).viewAllowed();
    }

    public boolean canEdit(UUID playerId) {
        return permissionsFor(playerId).editAllowed();
    }

    public boolean canInvite(UUID playerId) {
        return permissionsFor(playerId).inviteAllowed();
    }

    public boolean canManage(UUID playerId) {
        return permissionsFor(playerId).manageAllowed();
    }

    public boolean canLeave(UUID playerId) {
        TeamPermissions permissions = permissionsFor(playerId);
        return type == TeamType.MULTI && permissions.member() && !permissions.owner();
    }

    public boolean canDissolve(UUID playerId) {
        return type == TeamType.MULTI && isOwner(playerId);
    }

    public boolean canTransferOwnership(UUID playerId) {
        return type == TeamType.MULTI && isOwner(playerId);
    }

    public Team withName(String newName, long now) {
        return new Team(teamId, newName, type, ownerId, members, createdAt, now, revision + 1L);
    }

    public Team withNewMember(UUID playerId, long now) {
        Objects.requireNonNull(playerId, "playerId");
        if (type == TeamType.PERSONAL) {
            throw new IllegalStateException("personal team membership is fixed");
        }
        if (isMember(playerId)) {
            throw new IllegalArgumentException("player is already a member");
        }
        return withMember(TeamMember.readOnly(playerId), now);
    }

    public Team withMember(TeamMember member, long now) {
        Objects.requireNonNull(member, "member");
        if (type == TeamType.PERSONAL) {
            throw new IllegalStateException("personal team membership is fixed");
        }
        TeamMember normalized = member.playerId()
            .equals(ownerId) ? TeamMember.fullAccess(ownerId) : member;
        List<TeamMember> updated = new ArrayList<>(members);
        boolean replaced = false;
        for (int i = 0; i < updated.size(); i++) {
            if (updated.get(i)
                .playerId()
                .equals(normalized.playerId())) {
                updated.set(i, normalized);
                replaced = true;
                break;
            }
        }
        if (!replaced) updated.add(normalized);
        return new Team(teamId, name, type, ownerId, updated, createdAt, now, revision + 1L);
    }

    public Team withoutMember(UUID playerId, long now) {
        Objects.requireNonNull(playerId, "playerId");
        if (type == TeamType.PERSONAL) {
            throw new IllegalStateException("personal team membership is fixed");
        }
        if (isOwner(playerId)) {
            throw new IllegalArgumentException("owner must transfer ownership before leaving");
        }
        List<TeamMember> updated = new ArrayList<>(members);
        boolean removed = updated.removeIf(
            member -> member.playerId()
                .equals(playerId));
        if (!removed) return this;
        return new Team(teamId, name, type, ownerId, updated, createdAt, now, revision + 1L);
    }

    public Team withMemberPermissions(UUID playerId, boolean editAllowed, boolean inviteAllowed, long now) {
        Objects.requireNonNull(playerId, "playerId");
        if (type == TeamType.PERSONAL) {
            throw new IllegalStateException("personal team permissions are fixed");
        }
        if (isOwner(playerId)) {
            throw new IllegalArgumentException("owner permissions are implicit");
        }
        Optional<TeamMember> existing = findMember(playerId);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("player is not a member");
        }
        TeamMember updatedMember = existing.get()
            .withEditAllowed(editAllowed)
            .withInviteAllowed(inviteAllowed);
        List<TeamMember> updated = new ArrayList<>(members);
        for (int i = 0; i < updated.size(); i++) {
            if (updated.get(i)
                .playerId()
                .equals(playerId)) {
                updated.set(i, updatedMember);
                break;
            }
        }
        return new Team(teamId, name, type, ownerId, updated, createdAt, now, revision + 1L);
    }

    public Team withOwner(UUID newOwnerId, long now) {
        Objects.requireNonNull(newOwnerId, "newOwnerId");
        if (type == TeamType.PERSONAL) {
            throw new IllegalStateException("personal teams cannot transfer ownership");
        }
        if (isOwner(newOwnerId)) return this;
        if (!isMember(newOwnerId)) {
            throw new IllegalArgumentException("new owner must be a member");
        }
        List<TeamMember> updated = new ArrayList<>(members);
        boolean replaced = false;
        for (int i = 0; i < updated.size(); i++) {
            TeamMember member = updated.get(i);
            if (member.playerId()
                .equals(newOwnerId)) {
                updated.set(i, TeamMember.fullAccess(newOwnerId));
                replaced = true;
                break;
            }
        }
        if (!replaced) updated.add(TeamMember.fullAccess(newOwnerId));
        return new Team(teamId, name, type, newOwnerId, updated, createdAt, now, revision + 1L);
    }

    public Team withTimestampsAndRevision(long newCreatedAt, long newUpdatedAt, long newRevision) {
        return new Team(teamId, name, type, ownerId, members, newCreatedAt, newUpdatedAt, newRevision);
    }
}
