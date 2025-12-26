# SmartEdu Platform

A secure pedagogical platform with AI-powered quiz generation using RAG (Retrieval-Augmented Generation) and LLM (Large Language Model) technology.

## Features
- AI-powered quiz generation (RAG + LLM)
- Secure authentication and role-based access (Admin, Student)
- Course management and student enrollment
- Adaptive learning with AI agent
- H2 and PostgreSQL support

## Project Structure

```
src/main/java/com/smartedu/
├── config/              # Application configurations
├── auth/                # Authentication and authorization
├── course/              # Course management
├── enrollment/          # Student-course enrollments
├── quiz/                # Quiz generation and management
├── ai/                  # AI components (RAG, LLM, Agent)
```

## Prerequisites
- Java 17+ (will be upgraded to Java 21)
- Maven 3.8+

## Quick Start (H2 Database)
```bash
mvn spring-boot:run
```
The application will start at `http://localhost:8080`

### Default Credentials
| Role    | Username | Password   |
|---------|----------|------------|
| Admin   | admin    | admin123   |
| Student | student  | student123 |

## Using PostgreSQL
```bash
mvn spring-boot:run -Ppostgres
```
Set environment variables:
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`

## H2 Console
- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:smartedu`
- Username: `sa`

## Architecture

### Security
- Spring Security with role-based access control
- BCrypt password encoding
- ADMIN and STUDENT roles

### RAG Pipeline
1. Course content is chunked into semantic segments
2. Chunks are embedded into vectors
3. Vector similarity search retrieves relevant content
4. Only retrieved content is passed to the LLM

### AI Agent
- Decides quiz difficulty based on student history
- Determines number of questions
- Validates LLM output consistency
- Adapts learning path based on performance

## API Endpoints
See individual controller documentation for detailed endpoint information.

## License
MIT License
