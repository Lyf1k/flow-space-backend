package osipov.dev.flowspace.tasks;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.project.ProjectMemberRepository;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.dto.AssignTaskRequest;
import osipov.dev.flowspace.tasks.dto.ChangeTaskStatus;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.tasks.dto.UpdateTaskRequest;
import osipov.dev.flowspace.tasks.exceptions.TaskNotFoundException;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@Service
public class TasksService {
        private final ProjectMemberRepository memberRepository;
        private final UserRepository userRepository;
        private final CurrentUser currentUser;
        private final TasksRepository tasksRepository;

        public TasksService(
                        ProjectMemberRepository memberRepository,
                        UserRepository userRepository,
                        CurrentUser currentUser, TasksRepository tasksRepository) {
                this.memberRepository = memberRepository;
                this.userRepository = userRepository;
                this.currentUser = currentUser;
                this.tasksRepository = tasksRepository;
        }

        public TaskResponse createTask(UUID projectId, CreateTaskRequest request) {
                var user = currentUser.getId();
                var member = memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
                var createdBy = userRepository.findById(user)
                                .orElseThrow(UserNotFoundException::new);
                var project = member.getProject();

                UserEntity assignee = null;
                if (request.assigneeId() != null) {
                        assignee = userRepository.findById(request.assigneeId())
                                        .orElseThrow(UserNotFoundException::new);
                        memberRepository.findByProjectIdAndUserId(projectId, request.assigneeId())
                                        .orElseThrow(ProjectMemberNotFoundException::new);
                }
                var savedTask = tasksRepository.save(
                                new TaskEntity(
                                                project,
                                                assignee,
                                                createdBy,
                                                request.title(),
                                                request.description(),
                                                request.priority(),
                                                request.dueDate()));

                return toResponse(savedTask);

        }

        @Transactional(readOnly = true)
        public List<TaskResponse> getTasks(UUID projectId) {
                checkMember(projectId);
                var projects = tasksRepository.findAllByProject_Id(projectId).stream()
                                .map(task -> toResponse(task))
                                .toList();

                return projects;
        }

        @Transactional(readOnly = true)
        public TaskResponse getTaskById(UUID projectId, UUID taskId) {
                checkMember(projectId);
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }

                return toResponse(task);
        }

        @Transactional
        public TaskResponse updateTask(UUID projectId, UUID taskId, UpdateTaskRequest request) {
                checkMember(projectId);
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }

                task.updateDetails(request.title(), request.description(), request.priority(),
                                request.dueDate());
                return toResponse(task);
        }

        @Transactional
        public void delete(UUID projectId, UUID taskId) {
                checkMember(projectId);
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }

                tasksRepository.delete(task);

        }

        @Transactional
        public TaskResponse changeTaskStatus(ChangeTaskStatus status, UUID projectId, UUID taskId) {
                checkMember(projectId);
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }
                task.changeStatus(status.status());
                return toResponse(task);
        }

        @Transactional
        public TaskResponse assignTask(AssignTaskRequest request, UUID projectId, UUID taskId) {
                checkMember(projectId);
                var task = tasksRepository.findById(taskId).orElseThrow(TaskNotFoundException::new);
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }
                var assignUser = userRepository.findById(request.assigneeId()).orElseThrow(UserNotFoundException::new);
                memberRepository.findByProjectIdAndUserId(projectId, assignUser.getId())
                                .orElseThrow(ProjectMemberNotFoundException::new);
                task.assignTo(assignUser);
                return toResponse(task);
        }

        private void checkMember(UUID projectId) {
                var user = currentUser.getId();
                memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
        }

        private TaskResponse toResponse(TaskEntity task) {
                return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(),
                                task.getProject().getId(), task.getAssignee() != null
                                                ? task.getAssignee().getId()
                                                : null,
                                task.getPriority(), task.getStatus(),
                                task.getDueDate(),
                                task.getCreatedBy().getId(),
                                task.getCreatedAt(),
                                task.getUpdatedAt());
        }

}
