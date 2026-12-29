
package osipov.dev.flowspace.project;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectMemberResponse;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.project.exceptions.InsufficientProjectRoleException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberAlreadyExistsException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {

        private final ProjectRepository projectRepository;
        private final ProjectMemberRepository memberRepository;
        private final UserRepository userRepository;
        private final CurrentUser currentUser;

        public ProjectService(
                        ProjectRepository projectRepository,
                        ProjectMemberRepository memberRepository,
                        UserRepository userRepository,
                        CurrentUser currentUser) {
                this.projectRepository = projectRepository;
                this.memberRepository = memberRepository;
                this.userRepository = userRepository;
                this.currentUser = currentUser;
        }

        @Transactional
        public ProjectResponse create(CreateProjectRequest request) {
                var userId = currentUser.getId();

                UserEntity creator = userRepository.findById(userId)
                                .orElseThrow(UserNotFoundException::new);

                ProjectEntity project = new ProjectEntity(
                                request.name().trim(),
                                request.description(),
                                creator);

                ProjectEntity savedProject = projectRepository.save(project);

                ProjectMemberEntity owner = new ProjectMemberEntity(
                                savedProject,
                                creator,
                                ProjectRole.OWNER);

                memberRepository.save(owner);

                return toProjectResponse(savedProject, emptyStats());
        }

        @Transactional(readOnly = true)
        public List<ProjectResponse> getAll() {
                var userId = currentUser.getId();
                var members = memberRepository.findAllByUser_Id(userId);

                var projects = members.stream()
                                .map(ProjectMemberEntity::getProject)
                                .toList();

                if (projects.isEmpty()) {
                        return List.of();
                }

                var projectIds = projects.stream()
                                .map(ProjectEntity::getId)
                                .toList();

                var statsByProjectId = loadStats(projectIds);

                return projects.stream()
                                .map(project -> toProjectResponse(
                                                project,
                                                statsByProjectId.get(project.getId())))
                                .toList();
        }

        @Transactional(readOnly = true)
        public ProjectResponse getById(UUID id) {
                var projectMember = getCurrentUserMembership(id);
                var project = projectMember.getProject();

                var stats = loadStats(List.of(id)).get(id);

                return toProjectResponse(project, stats);
        }

        @Transactional(readOnly = true)
        public List<ProjectMemberResponse> getProjectMembersByProjectId(UUID projectId) {
                getCurrentUserMembership(projectId);

                var projectMembers = memberRepository
                                .findProjectMembersByProjectId(projectId);

                return projectMembers.stream()
                                .map(member -> {
                                        var memberUser = member.getUser();

                                        return new ProjectMemberResponse(
                                                        memberUser.getId(),
                                                        memberUser.getDisplayName(),
                                                        memberUser.getEmail(),
                                                        member.getRole(),
                                                        member.getJoinedAt());
                                })
                                .toList();
        }

        @Transactional
        public ProjectMemberResponse addMemberToProject(UUID projectId, String email) {
                var membership = getCurrentUserMembership(projectId);

                var userRole = membership.getRole();

                if (userRole != ProjectRole.OWNER && userRole != ProjectRole.ADMIN) {
                        throw new InsufficientProjectRoleException();
                }

                var userToAdd = userRepository
                                .findByEmail(email.trim().toLowerCase(Locale.ROOT))
                                .orElseThrow(UserNotFoundException::new);

                var existingMembership = memberRepository
                                .findByProjectIdAndUserId(projectId, userToAdd.getId());

                if (existingMembership.isPresent()) {
                        throw new ProjectMemberAlreadyExistsException();
                }

                var newMember = new ProjectMemberEntity(
                                membership.getProject(),
                                userToAdd,
                                ProjectRole.MEMBER);

                var savedMember = memberRepository.save(newMember);
                var newUser = savedMember.getUser();

                return new ProjectMemberResponse(
                                newUser.getId(),
                                newUser.getDisplayName(),
                                newUser.getEmail(),
                                savedMember.getRole(),
                                savedMember.getJoinedAt());
        }

        @Transactional
        public ProjectResponse updateProject(
                        UUID projectId,
                        String name,
                        String description) {

                var membership = getCurrentUserMembership(projectId);

                var userRole = membership.getRole();

                if (userRole != ProjectRole.OWNER && userRole != ProjectRole.ADMIN) {
                        throw new InsufficientProjectRoleException();
                }

                var project = membership.getProject();

                project.update(name, description);

                var stats = loadStats(List.of(projectId)).get(projectId);

                return toProjectResponse(project, stats);
        }

        @Transactional
        public void deleteProject(UUID projectId) {
                var membership = getCurrentUserMembership(projectId);

                if (membership.getRole() != ProjectRole.OWNER) {
                        throw new InsufficientProjectRoleException();
                }

                projectRepository.delete(membership.getProject());
        }

        private Map<UUID, ProjectStatsProjection> loadStats(
                        List<UUID> projectIds) {

                return projectRepository.findStatsByProjectIds(projectIds)
                                .stream()
                                .collect(Collectors.toMap(
                                                ProjectStatsProjection::getProjectId,
                                                Function.identity()));
        }

        private ProjectResponse toProjectResponse(
                        ProjectEntity project,
                        ProjectStatsProjection stats) {

                long totalTasks = stats.getTotalTasks();
                long completedTasks = stats.getCompletedTasks();
                long membersCount = stats.getMembersCount();

                double progress = totalTasks == 0
                                ? 0.0
                                : (double) completedTasks / totalTasks;

                return new ProjectResponse(
                                project.getId(),
                                project.getName(),
                                project.getDescription(),
                                project.getCreatedBy().getId(),
                                project.getCreatedAt(),
                                progress,
                                totalTasks,
                                completedTasks,
                                membersCount,
                                project.isArchived());
        }

        private ProjectStatsProjection emptyStats() {
                return new ProjectStatsProjection() {
                        @Override
                        public UUID getProjectId() {
                                return null;
                        }

                        @Override
                        public Long getTotalTasks() {
                                return 0L;
                        }

                        @Override
                        public Long getCompletedTasks() {
                                return 0L;
                        }

                        @Override
                        public Long getMembersCount() {
                                return 1L;
                        }
                };
        }

        private ProjectMemberEntity getCurrentUserMembership(UUID projectId) {
                var userId = currentUser.getId();

                return memberRepository.findByProjectIdAndUserId(projectId, userId)
                                .orElseThrow(ProjectMemberNotFoundException::new);
        }
}
