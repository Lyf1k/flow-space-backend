package osipov.dev.flowspace.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.testcontainers.postgresql.PostgreSQLContainer;

import jakarta.transaction.Transactional;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectMemberResponse;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.project.exceptions.InsufficientProjectRoleException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberAlreadyExistsException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@SpringBootTest(properties = {
                "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
                "app.jwt.expiration=3600000"
})
@Import(ProjectServiceIntegrationTest.PostgresTestConfiguration.class)
@Transactional
public class ProjectServiceIntegrationTest {
        @Autowired
        private ProjectRepository projectRepository;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ProjectMemberRepository memberRepository;

        @Autowired
        private ProjectService projectService;

        @Test
        void contextLoads() {

        }

        @TestConfiguration(proxyBeanMethods = false)
        static class PostgresTestConfiguration {
                @Bean
                @ServiceConnection
                PostgreSQLContainer postgresContainer() {
                        return new PostgreSQLContainer("postgres:18-alpine");
                }
        }

        @AfterEach
        void clearSecurityContext() {
                SecurityContextHolder.clearContext();
        }

        @Test
        void shouldCreateProject() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                UserEntity creator = new UserEntity("test@example.com", "passwordHash", "Creator");

                creator = userRepository.save(creator);
                UUID userId = creator.getId();
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId,
                                null,
                                List.of());

                SecurityContextHolder.getContext().setAuthentication(authentication);

                CreateProjectRequest request = new CreateProjectRequest(projectName, projectDescription);

                ProjectResponse response = projectService.create(request);

                assertThat(response).isNotNull();
                assertThat(response.id()).isNotNull();
                assertThat(response.name()).isEqualTo(projectName);
                assertThat(response.description()).isEqualTo(projectDescription);

                ProjectEntity savedProject = projectRepository.findById(response.id()).orElseThrow();

                assertThat(savedProject.getName()).isEqualTo(projectName);
                assertThat(savedProject.getDescription()).isEqualTo(projectDescription);

                var membership = memberRepository.findByProjectIdAndUserId(response.id(), userId).orElseThrow();

                assertThat(membership.getRole()).isEqualTo(ProjectRole.OWNER);
                assertThat(membership.getUser().getId()).isEqualTo(userId);
                assertThat(membership.getProject().getId()).isEqualTo(response.id());
        }

        @Test
        void shouldReturnAllProjectsOfCurrentUser() {
                UserEntity user = new UserEntity("test123@example.com", "passwordHash123", "User");

                user = userRepository.save(user);

                var authenticationUser = new UsernamePasswordAuthenticationToken(user.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest requestUser1 = new CreateProjectRequest("First project", "First descraption");
                CreateProjectRequest projectToBothUsers = new CreateProjectRequest("Second project",
                                "Second description");

                ProjectResponse responseUser1 = projectService.create(requestUser1);
                ProjectResponse responseUser2 = projectService.create(projectToBothUsers);

                UserEntity creator = new UserEntity("test@example.com", "passwordHash", "Creator");

                creator = userRepository.save(creator);

                UsernamePasswordAuthenticationToken authenticationCreator = new UsernamePasswordAuthenticationToken(
                                creator.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationCreator);

                ProjectResponse responseCreator = projectService
                                .create(new CreateProjectRequest("Third project", "Third description"));

                ProjectEntity userProject = projectRepository.findById(responseUser2.id()).orElseThrow();

                ProjectMemberEntity creatorMembership = new ProjectMemberEntity(userProject, creator,
                                ProjectRole.MEMBER);
                memberRepository.save(creatorMembership);

                List<ProjectResponse> creatorProjects = projectService.getAll();

                assertThat(creatorProjects).hasSize(2).extracting(ProjectResponse::id)
                                .containsExactlyInAnyOrder(responseUser2.id(), responseCreator.id());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                List<ProjectResponse> user2Projects = projectService.getAll();

                assertThat(user2Projects)
                                .hasSize(2)
                                .extracting(ProjectResponse::id)
                                .containsExactlyInAnyOrder(
                                                responseUser1.id(),
                                                responseUser2.id());

                ProjectMemberEntity projectMemberToBoth = new ProjectMemberEntity(userProject, creator,
                                ProjectRole.OWNER);
                memberRepository.save(projectMemberToBoth);
        }

        @Test
        void shouldReturnEmptyListWhenUserHaveNoMemberships() {
                UserEntity creator = new UserEntity("test@example.com", "passwordHash", "Creator");

                creator = userRepository.save(creator);

                UsernamePasswordAuthenticationToken authenticationCreator = new UsernamePasswordAuthenticationToken(
                                creator.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationCreator);

                List<ProjectResponse> creatorProjects = projectService.getAll();

                assertThat(creatorProjects).isEmpty();
        }

        @Test
        void shouldReturnProjectByIdWhenUserIsMember() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");

                user = userRepository.save(user);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(),
                                null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                ProjectResponse getByIdRequest = projectService.getById(project.id());

                assertThat(getByIdRequest.id()).isNotNull();
                assertThat(getByIdRequest.id()).isEqualTo(project.id());
                assertThat(getByIdRequest.name()).isEqualTo("Test project");
                assertThat(getByIdRequest.description()).isEqualTo("Test description");
                assertThat(getByIdRequest.createdBy()).isEqualTo(user.getId());
        }

        @Test
        void shouldThrowExceptionWhenProjectGetByIdWhenUserIsNotMember() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");

                user = userRepository.save(user);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(),
                                null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                UserEntity user2 = new UserEntity("test123@example.com", "passwordHash123", "Test user2");

                user2 = userRepository.save(user2);

                UsernamePasswordAuthenticationToken authenticationUser2 = new UsernamePasswordAuthenticationToken(
                                user2.getId(),
                                null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser2);

                assertThatThrownBy(() -> projectService.getById(project.id()))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
        }

        @Test
        void shouldAddMemberToProject() {
                UserEntity userToAdd = new UserEntity("test@example.com", "passwordHash", "Test user");
                userToAdd = userRepository.save(userToAdd);

                UserEntity userCreator = new UserEntity("test123@example.com", "password123", "Test user 2");
                userCreator = userRepository.save(userCreator);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                userCreator.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                ProjectMemberResponse member = projectService.addMemberToProject(project.id(), userToAdd.getEmail());

                ProjectMemberEntity projectMemberEntity = memberRepository
                                .findByProjectIdAndUserId(project.id(), member.userId()).orElseThrow();

                assertThat(projectMemberEntity.getUser()).isSameAs(userToAdd);
                assertThat(member.email()).isEqualTo(userToAdd.getEmail());
                assertThat(member.userId()).isEqualTo(userToAdd.getId());
        }

        @Test
        void shouldThrowExceptionWhenUserHaveNoRulesToAddMember() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UserEntity userMember = new UserEntity("test123@example.com", "password123", "Test user 2");
                userMember = userRepository.save(userMember);

                UserEntity userToAdd = new UserEntity("some@example.com", "password123", "Test user 2");
                userToAdd = userRepository.save(userToAdd);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                projectService.addMemberToProject(project.id(), userMember.getEmail());

                UsernamePasswordAuthenticationToken authenticationUserMember = new UsernamePasswordAuthenticationToken(
                                userMember.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUserMember);

                assertThatThrownBy(() -> projectService.addMemberToProject(project.id(), "some@example.com"))
                                .isInstanceOf(InsufficientProjectRoleException.class);
                assertThat(memberRepository.findByProjectIdAndUserId(project.id(), userToAdd.getId())).isEmpty();
        }

        @Test
        void shouldReturnProjectMembersByProjectId() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UserEntity userMember = new UserEntity("test123@example.com", "password123", "Test user 2");
                userMember = userRepository.save(userMember);

                UserEntity userToAdd = new UserEntity("some@example.com", "password123", "Test user 2");
                userToAdd = userRepository.save(userToAdd);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                projectService.addMemberToProject(project.id(), userMember.getEmail());
                projectService.addMemberToProject(project.id(), userToAdd.getEmail());

                List<ProjectMemberResponse> getProjectMembers = projectService
                                .getProjectMembersByProjectId(project.id());

                assertThat(getProjectMembers)
                                .extracting(ProjectMemberResponse::userId)
                                .containsExactlyInAnyOrder(userMember.getId(), userToAdd.getId(), user.getId());
        }

        @Test
        void shouldThrowExceptionWhenUserIsNotProjectMember() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UserEntity userMember = new UserEntity("test123@example.com", "password123", "Test user 2");
                userMember = userRepository.save(userMember);

                UserEntity userToAdd = new UserEntity("some@example.com", "password123", "Test user 2");
                userToAdd = userRepository.save(userToAdd);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());
                UsernamePasswordAuthenticationToken authenticationUserToAdd = new UsernamePasswordAuthenticationToken(
                                userToAdd.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                projectService.addMemberToProject(project.id(), userMember.getEmail());

                SecurityContextHolder.getContext().setAuthentication(authenticationUserToAdd);

                assertThatThrownBy(() -> projectService.getProjectMembersByProjectId(project.id()))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
        }

        @Test
        void shouldThrowExceptionWhenUserIsAlreadyExistInProject() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UserEntity userMember = new UserEntity("test123@example.com", "password123", "Test user 2");
                UserEntity savedUser = userRepository.save(userMember);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                projectService.addMemberToProject(project.id(), userMember.getEmail());
                assertThatThrownBy(() -> projectService.addMemberToProject(project.id(), savedUser.getEmail()))
                                .isInstanceOf(ProjectMemberAlreadyExistsException.class);

        }

        @Test
        void shouldThrowExceptionWhenUserNotMemberOfProject() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UserEntity userTest = new UserEntity("test12345@example.com", "passwordHash", "Test user");
                UserEntity savedUserTest = userRepository.save(userTest);

                UserEntity userNotMember = new UserEntity("test123@example.com", "password123", "Test user 2");
                UserEntity savedUserNotMember = userRepository.save(userNotMember);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                UsernamePasswordAuthenticationToken authenticationUserNotMember = new UsernamePasswordAuthenticationToken(
                                userNotMember.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                projectService.addMemberToProject(project.id(), savedUserTest.getEmail());

                SecurityContextHolder.getContext().setAuthentication(authenticationUserNotMember);

                assertThatThrownBy(() -> projectService.addMemberToProject(project.id(), savedUserNotMember.getEmail()))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
        }

        @Test
        void shouldThrowExceptionWhenUserToAdd() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                assertThatThrownBy(() -> projectService.addMemberToProject(project.id(), "some@example.com"))
                                .isInstanceOf(UserNotFoundException.class);

        }

        @Test
        void shouldReturnUpdatedProject() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                ProjectResponse response = projectService.updateProject(project.id(), "New name", "New description");
                assertThat(response.name()).isEqualTo("New name");
                assertThat(response.description()).isEqualTo("New description");
        }

        @Test
        void shouldThrowExceptionWhenUserHaveNoRulesToUpdateUpdatedProject() {
                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Test user");
                user = userRepository.save(user);
                UserEntity userMemberRole = new UserEntity("test123@example.com", "passwordHash", "Test user");
                userMemberRole = userRepository.save(userMemberRole);

                UsernamePasswordAuthenticationToken authenticationUser = new UsernamePasswordAuthenticationToken(
                                user.getId(), null, List.of());

                UsernamePasswordAuthenticationToken authenticationUserMemberRole = new UsernamePasswordAuthenticationToken(
                                userMemberRole.getId(), null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authenticationUser);

                CreateProjectRequest request = new CreateProjectRequest("Test project", "Test description");
                ProjectResponse project = projectService.create(request);

                projectService.addMemberToProject(project.id(), userMemberRole.getEmail());

                SecurityContextHolder.getContext().setAuthentication(authenticationUserMemberRole);

                assertThatThrownBy(() -> projectService.updateProject(project.id(), "New name", "New description"))
                                .isInstanceOf(InsufficientProjectRoleException.class);
                var savedPorject = projectService.getById(project.id());
                assertThat(savedPorject.name()).isEqualTo("Test project");
                assertThat(savedPorject.description()).isEqualTo("Test description");
        }

        @Test
        void shouldDeleteProject() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Creator");

                user = userRepository.save(user);
                UUID userId = user.getId();
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId,
                                null,
                                List.of());

                SecurityContextHolder.getContext().setAuthentication(authentication);

                CreateProjectRequest request = new CreateProjectRequest(projectName, projectDescription);

                ProjectResponse response = projectService.create(request);

                projectService.deleteProject(response.id());

                assertThat(projectRepository.findById(response.id())).isEmpty();
        }

        @Test
        void shouldThrowExceptionWhenUserNoRulesToDeleteProject() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                UserEntity user = new UserEntity("test@example.com", "passwordHash", "Creator");

                user = userRepository.save(user);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                user.getId(), null,
                                List.of());
                UserEntity userNoRules = new UserEntity("test123@example.com", "passwordHash", "Creator");

                userNoRules = userRepository.save(userNoRules);
                UsernamePasswordAuthenticationToken authenticationUserNoRules = new UsernamePasswordAuthenticationToken(
                                userNoRules.getId(), null,
                                List.of());

                SecurityContextHolder.getContext().setAuthentication(authentication);

                CreateProjectRequest request = new CreateProjectRequest(projectName, projectDescription);

                ProjectResponse createdProjectResponse = projectService.create(request);

                projectService.addMemberToProject(createdProjectResponse.id(), userNoRules.getEmail());

                SecurityContextHolder.getContext().setAuthentication(authenticationUserNoRules);

                assertThatThrownBy(() -> projectService.deleteProject(createdProjectResponse.id()))
                                .isInstanceOf(InsufficientProjectRoleException.class);

                assertThat(projectRepository.findById(createdProjectResponse.id())).isNotEmpty();
        }
}
