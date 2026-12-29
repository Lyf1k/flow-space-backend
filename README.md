# FlowSpace

**FlowSpace** is a backend application for collaborative project and task management. It provides a shared workspace where users can organize projects, collaborate with team members, track tasks, and discuss their progress through comments.

The application is built with Java and Spring Boot. It uses JWT-based authentication and role-based access control to manage access to project resources.

## Features

### Authentication
- User registration and login.
- JWT-based authentication.
- Retrieving the currently authenticated user's information.
- Secure password hashing.

### Project Management
- Create, retrieve, update, and delete projects.
- Retrieve all projects available to the authenticated user.
- View project details and statistics.
- Track task completion progress.
- Archive status support.

### Team Collaboration
- Add users to projects by email.
- Retrieve project members.
- Role-based access control.
- Restrict access to project resources to project members.

### Task Management
- Create, retrieve, update, and delete tasks.
- Change task status.
- Set task priority and due dates.
- Assign tasks to project members.
- Unassign tasks.

### Comments
- Add comments to tasks.
- Retrieve comments in chronological order.
- Delete comments.

## Access Control

FlowSpace uses role-based access control to manage project permissions.

| Role | Permissions |
| ---- | ----------- |
| `OWNER` | Full project management access, including project deletion and member management |
| `ADMIN` | Update project details and add project members |
| `MEMBER` | Access project resources and work with tasks and comments |

Additional restrictions:
- Only project members can access project resources.
- Only the project owner can delete a project.
- Only owners and administrators can update project details or add members.
- Tasks can only be assigned to users who belong to the corresponding project.

## Tech Stack

| Technology | Purpose |
| ---------- | ------- |
| Java 21 | Programming language |
| Spring Boot 4.2.0 | Application framework |
| Spring Web MVC | REST API |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Data persistence |
| Hibernate | ORM |
| PostgreSQL | Relational database |
| Flyway | Database migrations |
| JJWT 0.13.0 | JWT creation and validation |
| Jakarta Validation | Request validation |
| Spring Boot Actuator | Application monitoring |
| JUnit 5 / Mockito | Unit testing |
| Testcontainers | Database integration testing |

## Project Structure

The application is organized by functional modules:

```text
src/main/java/osipov/dev/flowspace/
├── auth/
├── user/
├── project/
├── tasks/
└── comments/
```

Each module contains the functionality and components related to its domain.

## Configuration

The application uses environment variables for database credentials and JWT configuration.

| Variable | Description |
| -------- | ----------- |
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC connection URL |
| `SPRING_DATASOURCE_USERNAME` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | Database password |
| `JWT_SECRET` | Secret key used for JWT operations |
| `JWT_EXPIRATION_MS` | JWT expiration time in milliseconds |

Example configuration for a local PostgreSQL instance:

```properties
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/flowspace
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=your_password
JWT_SECRET=your_secret_key
JWT_EXPIRATION_MS=3600000
```

Use your own database credentials and a securely generated JWT secret. Do not commit real credentials or secrets to the repository.

## Running the Application

### Prerequisites

- Java 21
- Maven
- PostgreSQL

### 1. Create a database

Create a PostgreSQL database named `flowspace`:

```sql
CREATE DATABASE flowspace;
```

### 2. Configure environment variables

Set the required environment variables before starting the application.

For example, on Linux or macOS:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/flowspace
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=your_password
export JWT_SECRET=your_secret_key
export JWT_EXPIRATION_MS=3600000
```

### 3. Run the application

```bash
mvn spring-boot:run
```

Flyway is enabled and applies database migrations during application startup. Hibernate uses `ddl-auto=validate` to validate the database schema against the entity mappings.

## Running Tests

Run the test suite with:

```bash
mvn test
```

The project uses Testcontainers with PostgreSQL for database integration testing. A working Docker environment is required for tests that start PostgreSQL containers.

## API Reference

All endpoints are prefixed with `/api`.

Protected endpoints require a valid JWT access token:

```http
Authorization: Bearer <access_token>
```

### Authentication

Base path: `/api/auth`

| Method | Endpoint | Description | Response |
| ------ | -------- | ----------- | -------- |
| POST | `/register` | Register a new user | `201 Created` |
| POST | `/login` | Authenticate a user and obtain a JWT | `200 OK` |
| GET | `/me` | Get the authenticated user's ID | `200 OK` |

### Projects

Base path: `/api/projects`

| Method | Endpoint | Description | Response |
| ------ | -------- | ----------- | -------- |
| POST | `/` | Create a project | `201 Created` |
| GET | `/` | Get all projects available to the current user | `200 OK` |
| GET | `/{projectId}` | Get project details and statistics | `200 OK` |
| PATCH | `/{projectId}` | Update project details | `200 OK` |
| DELETE | `/{projectId}` | Delete a project | `204 No Content` |

### Project Members

| Method | Endpoint | Description | Response |
| ------ | -------- | ----------- | -------- |
| GET | `/api/projects/{projectId}/members` | Get project members | `200 OK` |
| POST | `/api/projects/{projectId}/members` | Add a member by email | `200 OK` |

### Tasks

Base path: `/api/projects/{projectId}/tasks`

| Method | Endpoint | Description | Response |
| ------ | -------- | ----------- | -------- |
| POST | `/` | Create a task | `201 Created` |
| GET | `/` | Get all project tasks | `200 OK` |
| GET | `/{taskId}` | Get task details | `200 OK` |
| PATCH | `/{taskId}` | Update task details | `200 OK` |
| DELETE | `/{taskId}` | Delete a task | `204 No Content` |
| POST | `/{taskId}/status` | Change task status | `200 OK` |
| POST | `/{taskId}/assign` | Assign or unassign a task | `200 OK` |

### Comments

Base path: `/api/projects/{projectId}/tasks/{taskId}/comments`

| Method | Endpoint | Description | Response |
| ------ | -------- | ----------- | -------- |
| POST | `/` | Add a comment to a task | `201 Created` |
| GET | `/` | Get task comments in chronological order | `200 OK` |
| DELETE | `/{commentId}` | Delete a comment | `204 No Content` |

## Example Requests

### Register

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "email": "user@example.com",
  "password": "password123",
  "displayName": "John Doe"
}
```

### Login

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

### Create a Project

```http
POST /api/projects
Authorization: Bearer <access_token>
Content-Type: application/json
```

```json
{
  "name": "FlowSpace Development",
  "description": "Development of the FlowSpace application"
}
```

### Create a Task

```http
POST /api/projects/{projectId}/tasks
Authorization: Bearer <access_token>
Content-Type: application/json
```

```json
{
  "title": "Implement authentication",
  "description": "Add JWT-based authentication",
  "priority": "HIGH",
  "dueDate": "2026-12-31",
  "assigneeId": null
}
```

> Request examples illustrate the expected structure. Exact validation constraints and accepted enum values are defined by the corresponding DTOs.