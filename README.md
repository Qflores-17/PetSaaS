# PetSaaS

PetSaaS is a full-stack pet-care workspace for managing customers, pets, appointments, medical notes, and vaccination reminders in one calm, responsive interface.

[![PetSaaS CI](https://github.com/Qflores-17/PetSaaS/actions/workflows/ci.yml/badge.svg)](https://github.com/Qflores-17/PetSaaS/actions/workflows/ci.yml)
[![Deploy to Render](https://render.com/images/deploy-to-render-button.svg)](https://render.com/deploy?repo=https://github.com/Qflores-17/PetSaaS)

![PetSaaS customer and care dashboard](docs/petsaas-dashboard.png)

## What it does

- Manage customer contact details
- Add pets and connect them to their owners
- Search customers, pets, appointments, and care records
- Schedule visits and track their status
- Record medical observations and care instructions
- Track vaccination dates and surface overdue reminders
- Adapt cleanly to desktop and mobile screens

## Technology

- React 19, TypeScript, and Vite
- Spring Boot 4 and Spring Data JPA
- PostgreSQL
- Docker multi-stage production build
- GitHub Actions continuous integration
- Render Blueprint deployment

## Run locally

You need Node.js 22+, Java 21+, and PostgreSQL.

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

Open [http://localhost:5173](http://localhost:5173). The API health check is available at [http://localhost:8080/api/health](http://localhost:8080/api/health).

Database settings can be overridden with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.

## API

| Resource | Endpoint |
| --- | --- |
| Health | `/api/health` |
| Customers | `/api/customers` |
| Pets | `/api/pets` |
| Appointments | `/api/appointments` |
| Medical notes | `/api/medical-notes` |
| Vaccinations | `/api/vaccinations` |

Pet-associated resources support optional filtering with `?petId=`. Pets support customer filtering with `?customerId=`.

## Verification

```bash
cd frontend && npm run lint && npm run build
cd ../backend && ./mvnw test
```

GitHub Actions runs both checks on every push and pull request.

## Deploy a live copy

Click **Deploy to Render** above. The included Blueprint creates one Docker web service and one private PostgreSQL database. The production image builds the React frontend into the Spring Boot application, so the UI and API share one public URL.

Render will ask you to connect this GitHub repository and confirm the services before the first deployment.
