package osipov.dev.flowspace.tasks;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import osipov.dev.flowspace.tasks.dto.AssignTaskRequest;
import osipov.dev.flowspace.tasks.dto.ChangeTaskStatus;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.tasks.dto.UpdateTaskRequest;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
public class TasksController {
    private final TasksService taskService;

    public TasksController(TasksService taskService) {
        this.taskService = taskService;
    }

    @PostMapping()
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(@PathVariable("projectId") UUID projectId,
            @Valid @RequestBody CreateTaskRequest request) {
        return taskService.createTask(projectId, request);
    }

    @GetMapping()
    @ResponseStatus(HttpStatus.OK)
    public List<TaskResponse> getTasks(@PathVariable("projectId") UUID projectId) {
        return taskService.getTasks(projectId);
    }

    @GetMapping("/{taskId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse getTasksById(@PathVariable("projectId") UUID projectId,
            @PathVariable("taskId") UUID taskId) {
        return taskService.getTaskById(projectId, taskId);
    }

    @PatchMapping("/{taskId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse updateTask(@PathVariable("projectId") UUID projectId,
            @PathVariable("taskId") UUID taskId, @Valid @RequestBody UpdateTaskRequest request) {
        return taskService.updateTask(projectId, taskId, request);
    }

    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable("projectId") UUID projectId,
            @PathVariable("taskId") UUID taskId) {
        taskService.delete(projectId, taskId);
    }

    @PostMapping("/{taskId}/status")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse changeTaskStatus(@PathVariable("projectId") UUID projectId,
            @PathVariable("taskId") UUID taskId, @Valid @RequestBody ChangeTaskStatus request) {
        return taskService.changeTaskStatus(request, projectId, taskId);
    }

    @PostMapping("/{taskId}/assign")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse assignTask(@PathVariable("projectId") UUID projectId,
            @PathVariable("taskId") UUID taskId, @Valid @RequestBody AssignTaskRequest request) {
        return taskService.assignTask(request, projectId, taskId);
    }

}
