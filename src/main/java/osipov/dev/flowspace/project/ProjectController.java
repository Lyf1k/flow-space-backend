package osipov.dev.flowspace.project;

import osipov.dev.flowspace.project.dto.AddProjectMemberRequest;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectMemberResponse;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.project.dto.UpdateProjectRequest;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(
            @Valid @RequestBody CreateProjectRequest request) {
        return projectService.create(request);
    }

    @GetMapping()
    @ResponseStatus(HttpStatus.OK)
    public List<ProjectResponse> getAll() {
        return projectService.getAll();
    }

    @GetMapping("/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ProjectResponse getById(@PathVariable("projectId") UUID id) {
        return projectService.getById(id);
    }

    @GetMapping("/{projectId}/members")
    @ResponseStatus(HttpStatus.OK)
    public List<ProjectMemberResponse> getProjectMembers(@PathVariable("projectId") UUID id) {
        return projectService.getProjectMembersByProjectId(id);
    }

    @PostMapping("/{projectId}/members")
    public ProjectMemberResponse addMemberToProject(@PathVariable UUID projectId,
            @Valid @RequestBody AddProjectMemberRequest request) {
        return projectService.addMemberToProject(projectId, request.email());
    }

    @PatchMapping("/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ProjectResponse updateProject(@PathVariable("projectId") UUID projectId,
            @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.updateProject(projectId, request.name(), request.description());
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable("projectId") UUID projectId) {
        projectService.deleteProject(projectId);
    }
}