package osipov.dev.flowspace.project;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
public class ProjectServiceTest {

        @InjectMocks
        private ProjectService projectService;

        @Mock
        private CurrentUser currentUser;

        @Mock
        private ProjectRepository projectRepository;

        @Mock
        private ProjectMemberRepository memberRepository;

        @Mock
        private UserRepository userRepository;

        @Test
        void shouldCreateProject() {
                UUID userId = UUID.randomUUID();
                CreateProjectRequest request = new CreateProjectRequest(
                                "Test name", "Test description");
                UserEntity creator = mock(UserEntity.class);

                when(currentUser.getId()).thenReturn(userId);
                when(userRepository.findById(userId)).thenReturn(Optional.of(creator));
                when(creator.getId()).thenReturn(userId);
                when(projectRepository.save(any(ProjectEntity.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                var actual = projectService.create(request);
                ArgumentCaptor<ProjectEntity> captor = ArgumentCaptor.forClass(ProjectEntity.class);
                verify(projectRepository).save(captor.capture());

                ProjectEntity savedProject = captor.getValue();

                assertThat(actual.createdBy()).isEqualTo(userId);
                assertThat(actual.name()).isEqualTo("Test name");
                assertThat(actual.description()).isEqualTo("Test description");

                assertThat(savedProject.getCreatedBy()).isEqualTo(creator);
                assertThat(savedProject.getName()).isEqualTo("Test name");
                assertThat(savedProject.getDescription()).isEqualTo("Test description");

                ArgumentCaptor<ProjectMemberEntity> captor2 = ArgumentCaptor.forClass(ProjectMemberEntity.class);
                verify(memberRepository).save(captor2.capture());

                ProjectMemberEntity member = captor2.getValue();

                assertThat(member.getRole()).isEqualTo(ProjectRole.OWNER);
                assertThat(member.getUser()).isSameAs(creator);
                assertThat(member.getProject()).isSameAs(savedProject);

        }

        @Test
        void shouldThrowExceptionWhenUserNotFound() {
                UUID userId = UUID.randomUUID();
                CreateProjectRequest request = new CreateProjectRequest(
                                "Test name", "Test description");

                when(currentUser.getId()).thenReturn(userId);
                when(userRepository.findById(userId)).thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.create(request)).isInstanceOf(UserNotFoundException.class);

                verify(projectRepository, never()).save(any());
                verify(memberRepository, never()).save(any());
        }

        @Test
        void shouldGetAllProjects() {
                UUID projectId1 = UUID.randomUUID();
                UUID projectId2 = UUID.randomUUID();
                UUID creatorId1 = UUID.randomUUID();
                UUID creatorId2 = UUID.randomUUID();
                OffsetDateTime dateTimePorject1 = OffsetDateTime.now();
                OffsetDateTime dateTimePorject2 = OffsetDateTime.now();
                ProjectEntity project1 = mock(ProjectEntity.class);
                ProjectEntity project2 = mock(ProjectEntity.class);
                UserEntity creator1 = mock(UserEntity.class);
                UserEntity creator2 = mock(UserEntity.class);
                ProjectMemberEntity member1 = mock(ProjectMemberEntity.class);
                ProjectMemberEntity member2 = mock(ProjectMemberEntity.class);
                UUID userId = UUID.randomUUID();

                when(creator1.getId()).thenReturn(creatorId1);
                when(creator2.getId()).thenReturn(creatorId2);

                when(project1.getId()).thenReturn(projectId1);
                when(project1.getDescription()).thenReturn("Test description 1");
                when(project1.getName()).thenReturn("Test name 1");
                when(project1.getCreatedBy()).thenReturn(creator1);
                when(project1.getCreatedAt()).thenReturn(dateTimePorject1);

                when(project2.getId()).thenReturn(projectId2);
                when(project2.getDescription()).thenReturn("Test description 2");
                when(project2.getName()).thenReturn("Test name 2");
                when(project2.getCreatedBy()).thenReturn(creator2);
                when(project2.getCreatedAt()).thenReturn(dateTimePorject2);

                when(currentUser.getId()).thenReturn(userId);

                when(member1.getProject()).thenReturn(project1);
                when(member2.getProject()).thenReturn(project2);

                when(memberRepository.findAllByUser_Id(userId)).thenReturn(List.of(member1, member2));

                List<ProjectResponse> actual = projectService.getAll();

                assertThat(actual).hasSize(2);

                var projectResponse_1 = actual.getFirst();
                var projectResponse_2 = actual.getLast();

                assertThat(projectResponse_1.name()).isEqualTo(project1.getName());
                assertThat(projectResponse_1.id()).isEqualTo(project1.getId());
                assertThat(projectResponse_1.createdAt()).isEqualTo(project1.getCreatedAt());
                assertThat(projectResponse_1.createdBy()).isSameAs(creator1.getId());

                assertThat(projectResponse_2.name()).isEqualTo(project2.getName());
                assertThat(projectResponse_2.id()).isEqualTo(project2.getId());
                assertThat(projectResponse_2.createdAt()).isEqualTo(project2.getCreatedAt());
                assertThat(projectResponse_2.createdBy()).isSameAs(creator2.getId());

                verify(memberRepository).findAllByUser_Id(userId);
        }

        @Test
        void shouldReturnEmptyList() {
                UUID userId = UUID.randomUUID();
                List<ProjectMemberEntity> list = List.of();
                when(currentUser.getId()).thenReturn(userId);
                when(memberRepository.findAllByUser_Id(userId)).thenReturn(list);

                var actual = projectService.getAll();

                assertThat(actual).isNotNull().isEmpty();

                verify(memberRepository).findAllByUser_Id(userId);
        }

        @Test
        void shouldGetProjectById() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                UUID creatorId = UUID.randomUUID();

                OffsetDateTime createdAt = OffsetDateTime.now();

                UserEntity user = mock(UserEntity.class);
                ProjectEntity project = mock(ProjectEntity.class);
                ProjectMemberEntity member = mock(ProjectMemberEntity.class);

                when(user.getId()).thenReturn(creatorId);
                when(currentUser.getId()).thenReturn(userId);

                when(project.getId()).thenReturn(projectId);
                when(project.getCreatedBy()).thenReturn(user);
                when(project.getName()).thenReturn("Test project 1");
                when(project.getDescription()).thenReturn("Test description 1");
                when(project.getCreatedAt()).thenReturn(createdAt);

                when(member.getProject()).thenReturn(project);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));

                ProjectResponse response = projectService.getById(projectId);
                assertThat(response.id()).isEqualTo(project.getId());
                assertThat(response.name()).isEqualTo(project.getName());
                assertThat(response.description()).isEqualTo(project.getDescription());
                assertThat(response.createdAt()).isEqualTo(project.getCreatedAt());
                assertThat(response.createdBy()).isSameAs(project.getCreatedBy().getId());
        }

        @Test
        void shouldThrowExceptionWhenProjectMemberNotFound() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                when(currentUser.getId()).thenReturn(userId);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.getById(projectId))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
        }

        @Test
        void getProjectMembersByProjectId() {

                UUID currentUserId = UUID.randomUUID();
                UUID memberId_1 = UUID.randomUUID();
                String memberEmail_1 = "test123@email.com";
                UUID memberId_2 = UUID.randomUUID();
                String memberEmail_2 = "test456@email.com";
                UUID memberId_3 = UUID.randomUUID();
                String memberEmail_3 = "test789@email.com";

                UUID projectId = UUID.randomUUID();
                ProjectRole roleMember = ProjectRole.MEMBER;

                ProjectMemberEntity currentUserMembership = mock(ProjectMemberEntity.class);
                ProjectMemberEntity projectMember_1 = mock(ProjectMemberEntity.class);
                ProjectMemberEntity projectMember_2 = mock(ProjectMemberEntity.class);
                ProjectMemberEntity projectMember_3 = mock(ProjectMemberEntity.class);

                UserEntity user1 = mock(UserEntity.class);
                UserEntity user2 = mock(UserEntity.class);
                UserEntity user3 = mock(UserEntity.class);

                when(currentUser.getId()).thenReturn(currentUserId);

                when(memberRepository.findByProjectIdAndUserId(projectId, currentUserId))
                                .thenReturn(Optional.of(currentUserMembership));

                when(user1.getEmail()).thenReturn(memberEmail_1);
                when(user2.getEmail()).thenReturn(memberEmail_2);
                when(user3.getEmail()).thenReturn(memberEmail_3);

                when(user1.getId()).thenReturn(memberId_1);
                when(user2.getId()).thenReturn(memberId_2);
                when(user3.getId()).thenReturn(memberId_3);

                when(user1.getDisplayName()).thenReturn("Test user 1");
                when(user2.getDisplayName()).thenReturn("Test user 2");
                when(user3.getDisplayName()).thenReturn("Test user 3");

                when(projectMember_1.getUser()).thenReturn(user1);
                when(projectMember_2.getUser()).thenReturn(user2);
                when(projectMember_3.getUser()).thenReturn(user3);

                when(projectMember_1.getRole()).thenReturn(roleMember);
                when(projectMember_2.getRole()).thenReturn(roleMember);
                when(projectMember_3.getRole()).thenReturn(roleMember);
                when(currentUserMembership.getRole()).thenReturn(roleMember);

                when(memberRepository.findProjectMembersByProjectId(projectId))
                                .thenReturn(List.of(projectMember_1, projectMember_2, projectMember_3));

                List<ProjectMemberResponse> members = projectService.getProjectMembersByProjectId(projectId);
                var firstMember = members.get(0);

                assertThat(members).hasSize(3);
                assertThat(firstMember.role()).isEqualTo(ProjectRole.MEMBER);
                assertThat(members).extracting(ProjectMemberResponse::role).containsOnly(ProjectRole.MEMBER);
                assertThat(firstMember.email()).isEqualTo(memberEmail_1);
                assertThat(firstMember.userId()).isEqualTo(memberId_1);
                assertThat(firstMember.displayName()).isEqualTo("Test user 1");

                verify(memberRepository).findProjectMembersByProjectId(projectId);
                verify(memberRepository).findByProjectIdAndUserId(projectId, currentUserId);
        }

        @Test
        void shouldThrowExceptionWhenProjectMemberNotFoundWhenGettingProjectMembers() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                when(currentUser.getId()).thenReturn(userId);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());
                when(memberRepository.findProjectMembersByProjectId(projectId)).thenReturn(List.of());

                assertThatThrownBy(() -> projectService.getProjectMembersByProjectId(projectId))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
        }

        @Test
        void addMemberToProject() {
                UUID currentUserOwnerId = UUID.randomUUID();
                UUID toAddId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                UserEntity toAdd = mock(UserEntity.class);

                ProjectEntity project = mock(ProjectEntity.class);

                ProjectMemberEntity memberCurrentOwner = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(currentUserOwnerId);

                when(toAdd.getId()).thenReturn(toAddId);
                when(toAdd.getEmail()).thenReturn("testtoadd@example.com");
                when(toAdd.getDisplayName()).thenReturn("Test to add user");

                when(memberCurrentOwner.getProject()).thenReturn(project);
                when(memberCurrentOwner.getRole()).thenReturn(ProjectRole.OWNER);

                when(memberRepository.findByProjectIdAndUserId(projectId, currentUserOwnerId))
                                .thenReturn(Optional.of(memberCurrentOwner));
                when(memberRepository.findByProjectIdAndUserId(projectId, toAddId))
                                .thenReturn(Optional.empty());
                when(memberRepository.save(any(ProjectMemberEntity.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));
                when(userRepository.findByEmail(toAdd.getEmail()))
                                .thenReturn(Optional.of(toAdd));

                ProjectMemberResponse response = projectService.addMemberToProject(projectId, toAdd.getEmail());

                assertThat(response.userId()).isEqualTo(toAddId);
                assertThat(response.email()).isEqualTo("testtoadd@example.com");
                assertThat(response.displayName()).isEqualTo("Test to add user");
                assertThat(response.role()).isEqualTo(ProjectRole.MEMBER);

                ArgumentCaptor<ProjectMemberEntity> captor = ArgumentCaptor.forClass(ProjectMemberEntity.class);
                verify(memberRepository).save(captor.capture());
                ProjectMemberEntity savedMember = captor.getValue();

                assertThat(savedMember.getRole()).isEqualTo(ProjectRole.MEMBER);
                assertThat(savedMember.getUser()).isSameAs(toAdd);
        }

        @Test
        void shouldThrowsMemberWhenAnotherMemberTraingToAdd() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                UserEntity toAdd = mock(UserEntity.class);

                ProjectMemberEntity memberCurrentOwner = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(userId);

                when(memberCurrentOwner.getRole()).thenReturn(ProjectRole.MEMBER);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId))
                                .thenReturn(Optional.of(memberCurrentOwner));

                assertThatThrownBy(() -> projectService.addMemberToProject(projectId, toAdd.getEmail()))
                                .isInstanceOf(InsufficientProjectRoleException.class);
                verify(memberRepository, never()).save(any(ProjectMemberEntity.class));
        }

        @Test
        void shouldThrowExceptionWhenUserIsNotProjectMember() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                when(currentUser.getId()).thenReturn(userId);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> projectService.addMemberToProject(projectId, "test@email.comm"))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
                verify(memberRepository, never()).save(any(ProjectMemberEntity.class));
                verify(userRepository, never()).findByEmail(any(String.class));
        }

        @Test
        void shouldThrowExceptionWhenUserToAddNotFound() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member = mock(ProjectMemberEntity.class);
                when(currentUser.getId()).thenReturn(userId);
                when(member.getRole()).thenReturn(ProjectRole.OWNER);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
                when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
                assertThatThrownBy(() -> projectService.addMemberToProject(projectId, "test@EXAMPLE.com"))
                                .isInstanceOf(UserNotFoundException.class);

                verify(memberRepository, never()).save(any(ProjectMemberEntity.class));
        }

        @Test
        void shouldThrowExceptionWhenUserIsAlreadyExistInProject() {
                UUID userId = UUID.randomUUID();
                UUID userId2 = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                UserEntity user2 = mock(UserEntity.class);

                ProjectMemberEntity member = mock(ProjectMemberEntity.class);
                ProjectMemberEntity member2 = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(userId);
                when(member.getRole()).thenReturn(ProjectRole.OWNER);
                when(user2.getId()).thenReturn(userId2);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
                when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user2));
                when(memberRepository.findByProjectIdAndUserId(projectId, user2.getId()))
                                .thenReturn(Optional.of(member2));

                assertThatThrownBy(() -> projectService.addMemberToProject(projectId, "test@EXAMPLE.com"))
                                .isInstanceOf(ProjectMemberAlreadyExistsException.class);

                verify(memberRepository, never()).save(any(ProjectMemberEntity.class));
        }

        @Test
        void shouldAllowAdminAddToProject() {
                UUID currentUserOwnerId = UUID.randomUUID();
                UUID toAddId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                UserEntity toAdd = mock(UserEntity.class);

                ProjectEntity project = mock(ProjectEntity.class);

                ProjectMemberEntity memberCurrentOwner = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(currentUserOwnerId);

                when(toAdd.getId()).thenReturn(toAddId);
                when(toAdd.getEmail()).thenReturn("testtoadd@example.com");
                when(toAdd.getDisplayName()).thenReturn("Test to add user");

                when(memberCurrentOwner.getProject()).thenReturn(project);
                when(memberCurrentOwner.getRole()).thenReturn(ProjectRole.ADMIN);

                when(memberRepository.findByProjectIdAndUserId(projectId, currentUserOwnerId))
                                .thenReturn(Optional.of(memberCurrentOwner));
                when(memberRepository.findByProjectIdAndUserId(projectId, toAddId))
                                .thenReturn(Optional.empty());
                when(memberRepository.save(any(ProjectMemberEntity.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));
                when(userRepository.findByEmail(toAdd.getEmail()))
                                .thenReturn(Optional.of(toAdd));

                ProjectMemberResponse response = projectService.addMemberToProject(projectId, toAdd.getEmail());

                assertThat(response.userId()).isEqualTo(toAddId);
                assertThat(response.email()).isEqualTo("testtoadd@example.com");
                assertThat(response.displayName()).isEqualTo("Test to add user");
                assertThat(response.role()).isEqualTo(ProjectRole.MEMBER);

                ArgumentCaptor<ProjectMemberEntity> captor = ArgumentCaptor.forClass(ProjectMemberEntity.class);
                verify(memberRepository).save(captor.capture());
                var savedMember = captor.getValue();

                assertThat(savedMember.getRole()).isInstanceOf(ProjectRole.class);
                assertThat(savedMember.getRole()).isEqualTo(ProjectRole.MEMBER);
                assertThat(savedMember.getProject()).isSameAs(project);
                assertThat(savedMember.getUser()).isSameAs(toAdd);
        }

        @Test
        void shouldUpdateProjectWhenUserIsOwner() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member1 = mock(ProjectMemberEntity.class);

                UserEntity user = mock(UserEntity.class);

                ProjectEntity project = new ProjectEntity("Project 1", "Description 1", user);

                when(currentUser.getId()).thenReturn(userId);

                when(member1.getRole()).thenReturn(ProjectRole.OWNER);
                when(member1.getProject()).thenReturn(project);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member1));
                ProjectResponse response = projectService.updateProject(
                                projectId,
                                "Project 2",
                                "Description 2");

                assertThat(response.name()).isEqualTo("Project 2");
                assertThat(response.description()).isEqualTo("Description 2");
                assertThat(project.getName()).isEqualTo("Project 2");
                assertThat(project.getDescription()).isEqualTo("Description 2");
        }

        @Test
        void shouldUpdateProjectWhenUserIsAdmin() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member1 = mock(ProjectMemberEntity.class);

                UserEntity user = mock(UserEntity.class);

                ProjectEntity project = new ProjectEntity("Project 1", "Description 1", user);

                when(currentUser.getId()).thenReturn(userId);

                when(member1.getRole()).thenReturn(ProjectRole.ADMIN);
                when(member1.getProject()).thenReturn(project);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member1));
                ProjectResponse response = projectService.updateProject(
                                projectId,
                                "Project 2",
                                "Description 2");

                assertThat(response.name()).isEqualTo("Project 2");
                assertThat(response.description()).isEqualTo("Description 2");
                assertThat(project.getName()).isEqualTo("Project 2");
                assertThat(project.getDescription()).isEqualTo("Description 2");
        }

        @Test
        void shouldThrowExceptionWhenUserIsMember() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(userId);

                when(member.getRole()).thenReturn(ProjectRole.MEMBER);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
                assertThatThrownBy(() -> projectService.updateProject(
                                projectId,
                                "Project 2",
                                "Description 2")).isInstanceOf(InsufficientProjectRoleException.class);
        }

        @Test
        void shouldDeleteProjectWhenProjectMemberIsOwner() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member = mock(ProjectMemberEntity.class);

                ProjectEntity project = mock(ProjectEntity.class);

                when(member.getProject()).thenReturn(project);

                when(currentUser.getId()).thenReturn(userId);

                when(member.getRole()).thenReturn(ProjectRole.OWNER);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));

                projectService.deleteProject(projectId);
        }

        @Test
        void shouldThrowExceptionWhenDeletingProjectWhenProjectMemberRoleIsAdmin() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(userId);

                when(member.getRole()).thenReturn(ProjectRole.ADMIN);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));

                assertThatThrownBy(() -> projectService.deleteProject(projectId))
                                .isInstanceOf(InsufficientProjectRoleException.class);
                verify(projectRepository, never()).delete(any(ProjectEntity.class));
        }

        @Test
        void shouldThrowExceptionWhenDeletingProjectWhenProjectMemberRoleIsMember() {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();

                ProjectMemberEntity member = mock(ProjectMemberEntity.class);

                when(currentUser.getId()).thenReturn(userId);

                when(member.getRole()).thenReturn(ProjectRole.MEMBER);

                when(memberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));

                assertThatThrownBy(() -> projectService.deleteProject(projectId))
                                .isInstanceOf(InsufficientProjectRoleException.class);
                verify(projectRepository, never()).delete(any(ProjectEntity.class));
        }
}
