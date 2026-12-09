package osipov.dev.flowspace.tasks;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.project.ProjectMemberRepository;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.tasks.dto.UpdateTaskRequest;
import osipov.dev.flowspace.tasks.exceptions.TaskNotFoundException;
import osipov.dev.flowspace.user.User;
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

                User assignee = null;
                if (request.assigneeId() != null) {
                        assignee = userRepository.findById(request.assigneeId())
                                        .orElseThrow(UserNotFoundException::new);
                        memberRepository.findByProjectIdAndUserId(projectId, request.assigneeId())
                                        .orElseThrow(ProjectMemberNotFoundException::new);
                }
                var savedTask = tasksRepository.save(
                                new Task(
                                                project,
                                                assignee,
                                                createdBy,
                                                request.title(),
                                                request.description(),
                                                request.priority(),
                                                request.dueDate()));

                return new TaskResponse(
                                savedTask.getId(),
                                savedTask.getTitle(),
                                savedTask.getDescription(),
                                project.getId(),
                                savedTask.getAssignee() != null
                                                ? savedTask.getAssignee().getId()
                                                : null,
                                savedTask.getPriority(),
                                savedTask.getStatus(),
                                savedTask.getDueDate(),
                                savedTask.getCreatedBy().getId(),
                                savedTask.getCreatedAt(),
                                savedTask.getUpdatedAt());

        }

        @Transactional(readOnly = true)
        public List<TaskResponse> getTasks(UUID projectId) {
                var user = currentUser.getId();
                memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
                var projects = tasksRepository.findAllByProject_Id(projectId).stream()
                                .map(task -> new TaskResponse(task.getId(), task.getTitle(), task.getDescription(),
                                                task.getProject().getId(), task.getAssignee() != null
                                                                ? task.getAssignee().getId()
                                                                : null,
                                                task.getPriority(), task.getStatus(),
                                                task.getDueDate(),
                                                task.getCreatedBy().getId(),
                                                task.getCreatedAt(),
                                                task.getUpdatedAt()))
                                .toList();

                return projects;
        }

        @Transactional(readOnly = true)
        public TaskResponse getTaskById(UUID projectId, UUID taskId) {
                var user = currentUser.getId();
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }
                memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());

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

        @Transactional
        public TaskResponse updateTask(UUID projectId, UUID taskId, UpdateTaskRequest request) {
                var user = currentUser.getId();
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }
                memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
                task.updateDetails(request.title(), request.description(), request.priority(),
                                request.dueDate());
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

        @Transactional
        void delete(UUID projectId, UUID taskId) {
                var user = currentUser.getId();
                var task = tasksRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException());
                if (!task.getProject().getId().equals(projectId)) {
                        throw new TaskNotFoundException();
                }
                memberRepository.findByProjectIdAndUserId(projectId, user)
                                .orElseThrow(() -> new ProjectMemberNotFoundException());
                tasksRepository.delete(task);

        }

}
