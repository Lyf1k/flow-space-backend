
package osipov.dev.flowspace.project;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectMemberResponse;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.user.User;
import osipov.dev.flowspace.user.UserRepository;

import java.rmi.AccessException;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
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
                                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));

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
                                .orElseThrow(() -> new IllegalStateException("Project not found"));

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

                return projectMembers.stream().map(member -> {
                        var user = member.getUser();
                        return new ProjectMemberResponse(user.getId(), user.getDisplayName(), user.getEmail(),
                                        member.getRole(), member.getJoinedAt());
                }).toList();
        }

        @Transactional
        public ProjectMemberResponse addMemberToProject(UUID projectId, String email) {
                var userId = currentUser.getId();
                var members = memberRepository.findByProjectIdAndUserId(projectId, userId)
                                .orElseThrow(() -> new NoSuchElementException("This user not a member of project"));
                var userRole = members.getRole();
                if (userRole != ProjectRole.OWNER && userRole != ProjectRole.ADMIN) {
                        throw new IllegalArgumentException("Only admin or owner can invite people");
                }
                var userToAdd = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                                .orElseThrow(() -> new NoSuchElementException("Users with not found"));
                var existingMembership = memberRepository.findByProjectIdAndUserId(projectId, userToAdd.getId());
                if (!existingMembership.isEmpty()) {
                        throw new IllegalArgumentException("User already exist in project");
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
        // public ProjectResponse deleteById(UUID id) {
        // var userId = currentUser.getId();
        // var projectMember = memberRepository.findByProjectIdAndUserId(id, userId)
        // .orElseThrow(() -> new IllegalStateException("Project not found"));
        // var project = projectMember.getProject();\

        // }
}
