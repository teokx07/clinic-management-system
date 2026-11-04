# Clinic Appointment and Health Management System

A web-based Clinic Appointment and Health Management System developed using Java, Spring Boot, Thymeleaf and MySQL.

## 1. Project Overview

This project aims to provide a web-based platform for clinics to manage their daily operations, including:

- Patient Management
- Appointment Management
- Doctor Management
- Medical Records Management
- Prescription Management
- Billing and Payment Management

The system is designed for patients, doctors and receptionists.

Each clinic deployment will use its own database to keep clinic information separate.

## 2. Technologies Used

| Technology | Purpose |
|---|---|
| Java 25 | Programming language |
| Spring Boot 4.1.2 | Backend framework |
| Spring MVC | Web request handling |
| Thymeleaf | Server-side HTML templates |
| HTML, CSS, JavaScript | Frontend development |
| Bootstrap | Website styling |
| MySQL 8.4 | Database |
| Spring Data JPA | Database operations |
| Maven | Dependency management |
| IntelliJ IDEA | Development environment |
| DBeaver | Database management |

## 3. Prerequisites

Before running the project, install:

1. JDK 25
2. IntelliJ IDEA
3. MySQL Server 8.4 or compatible version
4. DBeaver Community (recommended)

Git is also required to clone the repository.

## 4. Clone the Repository

Open a terminal and run:

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
```

Open the cloned project in IntelliJ IDEA and wait for Maven to download the dependencies.

## 5. Database Setup

Each team member should create their own local database.

Open DBeaver and connect to the local MySQL server.

Execute:

```sql
CREATE DATABASE clinic_management;

CREATE USER 'clinic_app'@'localhost'
IDENTIFIED BY 'YOUR_OWN_PASSWORD';

GRANT ALL PRIVILEGES ON clinic_management.*
TO 'clinic_app'@'localhost';
```

Replace `YOUR_OWN_PASSWORD` with a strong password of your choice.

Each team member uses their own local database during development.

## 6. Configure Environment Variables

Open IntelliJ IDEA.

1. Select Run → Edit Configurations.
2. Select `ClinicManagementSystemApplication`.
3. Find Environment Variables.
4. Add the following variables:

| Variable | Value |
|---|---|
| DB_URL | jdbc:mysql://localhost:3306/clinic_management |
| DB_USERNAME | clinic_app |
| DB_PASSWORD | Your own MySQL password |

Do not commit or share your actual database password.

## 7. Run the Application

Run the main application class:

`ClinicManagementSystemApplication.java`

The application runs at:

http://localhost:8080

The Patient Management page is available at:

http://localhost:8080/patients

## 8. Important Notes

- Do not upload database passwords, API keys or other credentials to GitHub.
- Each team member should use their own local MySQL database.
- Do not modify shared project configurations without discussing with the team.
- Use fictional patient and doctor information during development and testing.
- Follow the agreed package structure and naming conventions when developing modules.

## 9. Team Development

All team members should work on their assigned modules using the shared GitHub repository.

Before making changes, pull the latest code from the shared repository.

Create separate branches for individual development and merge completed work through pull requests.

## 10. Project Status

The project is currently under development. Features and modules will be added progressively.
