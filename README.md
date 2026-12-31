# PetSaaS

PetSaaS is a full-stack veterinary practice management prototype designed to bring customer records, patient information, scheduling, medical notes, and vaccination reminders into one responsive workspace.

[![PetSaaS CI](https://github.com/Qflores-17/PetSaaS/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Qflores-17/PetSaaS/actions/workflows/ci.yml)

![PetSaaS redesigned veterinary EMR practice overview](docs/petsaas-emr-overview.png)

*Practice overview from the frontend development branch, rendered with fictional demo records.*

## Project highlights

- Manage customer contact information and pet profiles
- Connect pets to their owners
- Schedule appointments and track visit status
- Record medical observations and care instructions
- Track vaccinations and upcoming care reminders
- Search records through a responsive React interface
- Use REST APIs to communicate with a PostgreSQL database

## Security development

PetSaaS is being developed toward a multi-clinic architecture, where staff permissions and clinic ownership determine which records a user can access.

The [security feature branch](https://github.com/Qflores-17/PetSaaS/tree/security/clinic-isolation) currently includes:

- Spring Security authentication and authorization
- Receptionist, veterinarian, and clinic administrator roles
- Database-backed staff accounts with hashed passwords
- Clinic-specific access controls for customers, pets, appointments, medical notes, vaccinations, exam templates, and exam records
- Server-side validation of record ownership, pet-to-customer assignments, and exam patient, appointment, template, and answer-field relationships
- Protection of historical exams by preventing edits or deletion of referenced templates
- Double-booking protection and database uniqueness constraints
- CSRF protection and deny-by-default endpoint authorization
- **80 passing automated backend tests**, verified locally on an isolated test database

These features are under development and have not been merged into the main demo. PostgreSQL schema migrations, secure account provisioning, frontend login, and integration remain in progress. The isolated test database verifies access boundaries across two fictional clinics; production database migration and validation are still required.

## Veterinary EMR workspace (frontend development)

The [frontend design branch](https://github.com/Qflores-17/PetSaaS/tree/frontend/dashboard-refresh) reworks the interface around veterinary practice workflows:

- Clinical workspace with a persistent navigation sidebar and dedicated practice overview
- Client and patient directories, care history, and structured examination forms
- Scheduling Desk with day, week, and all-appointment views
- Provider calendar preview with parallel veterinarian schedules and blocked time
- Team Inbox preview for internal staff communications, patient context, and message priority
- Patient Flow preview for check-in, room assignment, waiting time, exams, and checkout

The redesigned frontend passes local lint and production build checks. Provider scheduling, Team Inbox, and Patient Flow are interactive prototypes using fictional data; their backend models and APIs are not implemented yet. The screenshots show the actual frontend development branch (`a5d8ccc`) rendered against fictional test data, not a deployed or production system.

### Provider scheduling

![Provider scheduling with parallel veterinarian calendars](docs/petsaas-provider-schedule.png)

### Patient flow and exam rooms

![Patient flow board showing check-in, rooming, exams and checkout](docs/petsaas-patient-flow.png)

### Team inbox

![Team inbox with sample clinical staff messages](docs/petsaas-team-inbox.png)

## Architecture

```text
React + TypeScript
        |
        v
Spring Boot REST API
        |
        v
Spring Security (feature branch)
        |
        v
Controllers and Spring Data JPA
        |
        v
PostgreSQL
```

## Technology stack

| Layer | Technology |
| --- | --- |
| Frontend | React 19, TypeScript, Vite |
| Backend | Java, Spring Boot 4 |
| Data access | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Security | Spring Security (feature branch) |
| Testing | JUnit, Mockito, MockMvc, H2 (feature branch) |
| CI/CD | GitHub Actions |
| Deployment | Docker, Render Blueprint |

## API overview

| Resource | Endpoint |
| --- | --- |
| Health | `/api/health` |
| Customers | `/api/customers` |
| Pets | `/api/pets` |
| Appointments | `/api/appointments` |
| Medical notes | `/api/medical-notes` |
| Vaccinations | `/api/vaccinations` |
| Exam templates (feature branch) | `/api/exam-templates` |
| Exam records (feature branch) | `/api/exam-records` |

Pet-associated resources support optional filtering by `?petId=`. Pets support filtering by `?customerId=`.

## Run the current demo locally

Requirements: Node.js 22+, Java 21+, and PostgreSQL.

Create a local PostgreSQL database named `petsaas`, then start the backend:

```bash
cd backend
./mvnw spring-boot:run
```

In a second terminal, start the frontend:

```bash
cd frontend
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173).

API health check: [http://localhost:8080/api/health](http://localhost:8080/api/health).

Database configuration can be overridden with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`. Never commit real credentials.

Use fictional records for the demo. The security feature branch requires a separate database migration before running against an existing database.

## Testing

From the respective application directories:

```bash
# Frontend
npm run lint
npm run build

# Backend
./mvnw test
```

GitHub Actions runs frontend and backend checks on pushes and pull requests.

## Roadmap

- [x] Customer and pet management
- [x] Appointment scheduling and care records
- [x] Staff authentication and role-based authorization (feature branch)
- [x] Clinic isolation for customers, pets, and appointments (feature branch)
- [x] Clinic isolation for remaining clinical records and exam templates (feature branch)
- [ ] PostgreSQL schema migrations and staff account provisioning
- [x] Clinical workspace redesign and scheduling views (frontend design branch)
- [x] Provider scheduling, Team Inbox, and Patient Flow previews (fictional data)
- [ ] Provider availability, appointment duration, room assignments, and internal messaging APIs
- [ ] Secure React login and role-aware navigation
- [ ] Frontend dependency security review
- [ ] Two-clinic demonstration with fictional data
- [ ] Production readiness and deployment

## Demo deployment

The included Render Blueprint and Docker build support deployment of the current prototype. The React frontend is bundled into the Spring Boot application so the UI and API can share a URL.

[Deploy the prototype to Render](https://render.com/deploy?repo=https://github.com/Qflores-17/PetSaaS)

This is a portfolio prototype, not a production veterinary records system. Do not use it for real customer or patient information until the security and deployment work is complete.

## Developer

**Q. Flores** · [GitHub](https://github.com/Qflores-17)
