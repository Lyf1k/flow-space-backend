
package osipov.dev.flowspace.project;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectMemberResponse;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.project.exceptions.InsufficientProjectRoleException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberAlreadyExistsException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.ProjectNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.user.User;
import osipov.dev.flowspace.user.UserRepository;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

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

                User creator = userRepository.findById(userId)
                                .orElseThrow(() -> new UserNotFoundException());

                ProjectEntity project = new ProjectEntity(
                                request.name().trim(),
                                request.description(),
                                creator);

                ProjectEntity savedProject = projectRepository.save(project);

                ProjectMember owner = new ProjectMember(
                                savedProject,
                                creator,
                                ProjectRole.OWNER);

                memberRepository.save(owner);

                return new ProjectResponse(
                                savedProject.getId(),
                                savedProject.getName(),
                                savedProject.getDescription(),
                                creator.getId(),
                                savedProject.getCreatedAt());
        }

        public List<ProjectResponse> getAll() {
                var userId = currentUser.getId();
                var members = memberRepository.findAllByUser_Id(userId);

                return members.stream().map(member -> {
                        var project = member.getProject();

                        return new ProjectResponse(
                                        project.getId(),
                                        project.getName(),
                                        project.getDescription(),
                                        project.getCreatedBy().getId(),
                                        project.getCreatedAt());
                }).toList();
        }

        public ProjectResponse getById(UUID id) {
                var userId = currentUser.getId();
                var projectMember = memberRepository.findByProjectIdAndUserId(id, userId)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());

                var project = projectMember.getProject();
                return new ProjectResponse(
                                project.getId(),
                                project.getName(),
                                project.getDescription(),
                                project.getCreatedBy().getId(),
                                project.getCreatedAt());
        }

        public List<ProjectMemberResponse> getProjectMembersByProjectId(UUID projectId) {
                var projectMembers = memberRepository.findProjectMembersByProjectId(projectId);
                var user = currentUser.getId();
                var projectMember = memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
                var userRole = projectMember.getRole();
                if (userRole != ProjectRole.ADMIN && userRole != ProjectRole.MEMBER && userRole != ProjectRole.OWNER) {
                        throw new InsufficientProjectRoleException();
                }

                return projectMembers.stream().map(member -> {
                        var memberUser = member.getUser();
                        return new ProjectMemberResponse(memberUser.getId(), memberUser.getDisplayName(),
                                        memberUser.getEmail(),
                                        member.getRole(), member.getJoinedAt());
                }).toList();
        }

        @Transactional
        public ProjectMemberResponse addMemberToProject(UUID projectId, String email) {
                var members = getCurrentUserMembership(projectId);
                var userRole = members.getRole();
                if (userRole != ProjectRole.OWNER && userRole != ProjectRole.ADMIN) {
                        throw new InsufficientProjectRoleException();
                }
                var userToAdd = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                                .orElseThrow(() -> new UserNotFoundException());
                var existingMembership = memberRepository.findByProjectIdAndUserId(projectId, userToAdd.getId());
                if (!existingMembership.isEmpty()) {
                        throw new ProjectMemberAlreadyExistsException();
                }
                var newMember = new ProjectMember(
                                members.getProject(),
                                userToAdd,
                                ProjectRole.MEMBER);
                var savedMember = memberRepository.save(newMember);
                var newUserMember = savedMember.getUser();
                return new ProjectMemberResponse(newUserMember.getId(), newUserMember.getDisplayName(),
                                newUserMember.getEmail(), newMember.getRole(), newMember.getJoinedAt());
        }

        @Transactional
        public ProjectResponse updateProject(UUID projectId, String name, String description) {
                var members = getCurrentUserMembership(projectId);
                var userRole = members.getRole();
                if (userRole != ProjectRole.OWNER && userRole != ProjectRole.ADMIN) {
                        throw new InsufficientProjectRoleException();
                }
                var project = members.getProject();
                project.update(name, description);
                return new ProjectResponse(project.getId(), project.getName(), project.getDescription(),
                                project.getCreatedBy().getId(),
                                project.getCreatedAt());

        }

        @Transactional
        public void deleteProject(UUID projectId) {
                var members = getCurrentUserMembership(projectId);
                var userRole = members.getRole();
                if (userRole != ProjectRole.OWNER) {
                        throw new InsufficientProjectRoleException();
                }
                var project = members.getProject();
                projectRepository.delete(project);
        }

        private ProjectMember getCurrentUserMembership(UUID projectId) {
                var userId = currentUser.getId();
                var members = memberRepository.findByProjectIdAndUserId(projectId, userId)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
                return members;
        }
}
