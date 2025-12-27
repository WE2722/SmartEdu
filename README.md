# SmartEdu Platform

![Java](https://img.shields.io/badge/Java-17+-green?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-green?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

A secure, enterprise-grade pedagogical platform with AI-powered quiz generation using **RAG (Retrieval-Augmented Generation)** and **LLM (Large Language Model)** technology. SmartEdu combines advanced educational features with intelligent AI capabilities to deliver a comprehensive learning management system.

## 🎯 Overview

SmartEdu is an intelligent learning platform designed for educational institutions seeking to modernize their course delivery and assessment methods. The platform leverages cutting-edge AI technology to automatically generate contextually relevant quizzes, provide personalized learning experiences, and streamline course administration.

## ✨ Core Features

### 📚 Course Management
- **Course Creation & Management**: Create, update, and manage courses with descriptions and metadata
- **Course Browsing**: Students can discover and browse available courses with filtering options
- **Course Content**: Organize course materials and learning resources
- **Enrollment Management**: Handle student enrollments, track enrollment status, and manage course capacity
- **Progress Tracking**: Monitor student progress with real-time metrics and completion rates

### 🤖 AI-Powered Learning
- **Intelligent Quiz Generation**: Automatically generate quizzes from course content using RAG + LLM
- **Context-Aware Questions**: AI generates questions that are contextually relevant to course materials
- **Adaptive Assessment**: Quizzes adapt based on student performance and learning patterns
- **Quiz Generation Dashboard**: Admin dashboard for monitoring and managing quiz generation
- **Multiple Question Types**: Support for various question formats and difficulty levels

### 👤 Authentication & Authorization
- **Secure Authentication**: Spring Security-based authentication with password hashing
- **Role-Based Access Control (RBAC)**:
  - **Admin Role**: Full platform management capabilities
  - **Student Role**: Access to courses, quizzes, and progress tracking
- **Session Management**: Secure session handling with timeout protection
- **User Management**: Admin interface for user creation and management

### 📊 Student Dashboard
- **Learning Overview**: Dashboard showing enrolled courses and progress
- **Course Performance**: Visual progress indicators for each enrolled course
- **Quiz History**: Track quiz attempts, scores, and completion status
- **Learning Analytics**: Personal learning statistics and achievements
- **Quick Actions**: Quick links to take quizzes, view courses, and track progress

### 🏛️ Admin Dashboard
- **System Overview**: Comprehensive view of platform metrics
- **User Management**: Create, edit, and manage user accounts
- **Course Administration**: Manage all courses and course materials
- **Enrollment Oversight**: Monitor student enrollments and unenrollments
- **RAG Management**: Configure and manage RAG embeddings
- **Analytics & Reporting**: Track platform usage and learning metrics

### 🔐 Security Features
- **Password Security**: Bcrypt-based password hashing
- **CSRF Protection**: Cross-site request forgery prevention
- **Authorization Checks**: Method-level and URL-level access control
- **Secure Session Management**: Timeout and invalidation mechanisms
- **Input Validation**: Server-side validation for all user inputs

## 📂 Project Architecture

```
src/main/java/com/smartedu/
├── SmartEduApplication.java          # Application entry point
├── admin/                             # Admin controllers and operations
│   ├── AdminCourseController.java
│   ├── AdminDashboardController.java
│   ├── AdminEnrollmentController.java
│   ├── AdminUserController.java
│   └── AdminRAGController.java
├── ai/                                # AI components and integrations
│   ├── AIApiController.java          # REST endpoints for AI services
│   ├── config/                       # AI configuration
│   ├── embedding/                    # Embedding models
│   ├── llm/                          # Large Language Model integration
│   ├── quiz/                         # Quiz generation logic
│   └── rag/                          # Retrieval-Augmented Generation
├── auth/                              # Authentication and security
│   ├── User.java                     # User entity
│   ├── UserService.java
│   ├── AuthController.java
│   └── SecurityConfig.java
├── course/                            # Course management
│   ├── Course.java
│   ├── CourseService.java
│   └── CourseController.java
├── enrollment/                        # Student enrollments
│   ├── Enrollment.java               # Enrollment entity with status tracking
│   ├── EnrollmentService.java
│   ├── EnrollmentStatus.java         # ACTIVE, COMPLETED, CANCELLED
│   └── EnrollmentController.java
├── quiz/                              # Quiz management
│   ├── Quiz.java
│   ├── QuizService.java
│   ├── QuizQuestion.java
│   └── QuizAttempt.java
├── student/                           # Student-specific operations
│   ├── StudentCourseController.java  # Student course interactions
│   ├── StudentQuizController.java    # Quiz taking interface
│   └── StudentProgressController.java
└── config/                            # Application configuration
    ├── DataInitializer.java          # Sample data initialization
    └── WebConfig.java
```

## 🛠️ Technology Stack

| Layer | Technologies |
|-------|--------------|
| **Backend** | Spring Boot 3.2.0, Spring Data JPA, Spring Security |
| **Database** | H2 (Development), PostgreSQL (Production) |
| **Frontend** | Thymeleaf, Bootstrap 5, HTML5, JavaScript |
| **AI/ML** | LLM Integration, RAG (Retrieval-Augmented Generation) |
| **Build Tool** | Maven 3.8+ |
| **Java** | Java 17+ (Prepared for Java 21) |

## 📋 Prerequisites

- **Java 17 or higher** (JDK 17+)
- **Maven 3.8 or higher**
- **Git** (for version control)
- **PostgreSQL 12+** (optional, for production deployment)

## 🚀 Quick Start Guide

### 1. Clone the Repository
```bash
git clone https://github.com/yourusername/SmartEdu.git
cd SmartEdu
```

### 2. Build the Project
```bash
mvn clean package -DskipTests
```

### 3. Run with H2 Database (Development)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Or if you prefer to use the JAR file:
```bash
java -jar target/smartedu-1.0.0-SNAPSHOT.jar --spring.profiles.active=h2
```

The application will be available at: `http://localhost:8080`

### 4. Access the Application

#### Login Credentials
| Role | Username | Password |
|------|----------|----------|
| Admin | `admin` | `admin123` |
| Student | `student` | `student123` |

#### Navigation
- **Admin Dashboard**: `http://localhost:8080/admin/dashboard`
- **Student Dashboard**: `http://localhost:8080/student/dashboard`
- **Login Page**: `http://localhost:8080/login`
- **H2 Console**: `http://localhost:8080/h2-console`

## 🗄️ Database Configuration

### Development (H2 In-Memory Database)
The application uses H2 by default, which creates an in-memory database that resets on application restart.

**H2 Console Access:**
- **URL**: `http://localhost:8080/h2-console`
- **JDBC URL**: `jdbc:h2:mem:smartedu`
- **Username**: `sa`
- **Password**: (leave blank)

### Production (PostgreSQL)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

**Environment Variables:**
```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=smartedu
export DB_USERNAME=postgres
export DB_PASSWORD=yourpassword
```

Or set in `application-postgres.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/smartedu
    username: postgres
    password: yourpassword
```

## 📝 Configuration Files

| File | Purpose |
|------|---------|
| `application.yml` | Base configuration |
| `application-h2.yml` | H2 database configuration |
| `application-postgres.yml` | PostgreSQL configuration |
| `application-test.yml` | Test configuration |

## 🔧 Project Structure - Frontend Templates

```
src/main/resources/templates/
├── index.html                    # Landing page
├── layout/
│   └── main.html               # Master layout template
├── auth/
│   └── login.html              # Login page
├── admin/
│   ├── dashboard.html          # Admin dashboard
│   ├── courses/                # Course management
│   │   ├── list.html
│   │   ├── form.html
│   │   ├── view.html
│   │   └── content.html
│   ├── enrollments/            # Enrollment management
│   ├── users/                  # User management
│   └── rag/                    # RAG configuration
└── student/
    ├── dashboard.html          # Student dashboard
    ├── courses/                # Course browsing
    │   ├── browse.html
    │   ├── list.html
    │   └── view.html
    ├── quizzes/                # Quiz interface
    │   ├── list.html
    │   ├── generate.html
    │   ├── take.html
    │   └── result.html
    └── progress/               # Progress tracking
```

## 🎓 Usage Examples

### For Students
1. **Enroll in a Course**: Navigate to "Browse More Courses" and click "Enroll"
2. **Take a Quiz**: Go to your course and click the "Generate Quiz" button
3. **Track Progress**: View your progress on the progress tracking page
4. **Unenroll from Course**: Remove course from your enrollment list

### For Administrators
1. **Create a Course**: Admin Dashboard → Courses → Create New Course
2. **Manage Users**: Admin Dashboard → Users → Create/Edit/Delete Users
3. **View Analytics**: Admin Dashboard → View enrollment and completion statistics
4. **Configure RAG**: Admin Dashboard → RAG Settings → Upload course materials

## 🔐 Security Notes

- **Never commit credentials** to version control
- **Use environment variables** for sensitive configuration
- **Change default passwords** before deploying to production
- **Enable HTTPS** in production environments
- **Implement API rate limiting** for public endpoints
- **Regular security audits** and dependency updates

## 📦 Maven Profiles

```bash
# Development (H2)
mvn clean install -Ph2

# Production (PostgreSQL)
mvn clean install -Ppostgres

# Skip tests
mvn clean install -DskipTests

# Run tests
mvn test
```

## 🐛 Troubleshooting

### Port 8080 Already in Use
```bash
# Windows
netstat -ano | findstr :8080
taskkill /PID <PID> /F

# Linux/Mac
lsof -i :8080
kill -9 <PID>
```

### Database Connection Issues
- Verify PostgreSQL is running (for production)
- Check environment variables are set correctly
- Review logs in the console output

### Build Failures
```bash
# Clean and rebuild
mvn clean -X
rm -rf ~/.m2/repository
mvn clean package -DskipTests
```

## 📚 API Endpoints

### Student Endpoints
- `GET /student/dashboard` - View student dashboard
- `GET /student/courses` - View enrolled courses
- `GET /student/courses/browse` - Browse all courses
- `POST /student/courses/{id}/enroll` - Enroll in a course
- `POST /student/courses/{id}/unenroll` - Unenroll from a course
- `GET /student/quizzes` - View available quizzes
- `POST /student/quizzes/generate/{courseId}` - Generate quiz
- `GET /student/progress` - View learning progress

### Admin Endpoints
- `GET /admin/dashboard` - View admin dashboard
- `GET /admin/courses` - List all courses
- `POST /admin/courses` - Create a new course
- `PUT /admin/courses/{id}` - Update course
- `DELETE /admin/courses/{id}` - Delete course
- `GET /admin/users` - List all users
- `POST /admin/users` - Create new user
- `GET /admin/enrollments` - View all enrollments

### AI API Endpoints
- `POST /api/ai/quiz/generate` - Generate quiz from course material
- `POST /api/ai/rag/index` - Index course content for RAG
- `GET /api/ai/embeddings` - Get document embeddings

## 🚀 Deployment

### Docker Deployment
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/smartedu-1.0.0-SNAPSHOT.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar","--spring.profiles.active=postgres"]
```

### Cloud Deployment (AWS, Azure, GCP)
- Deploy JAR file to cloud platform
- Set environment variables for database configuration
- Configure security groups and firewall rules
- Set up SSL/TLS certificates for HTTPS

## 🤝 Contributing

Contributions are welcome! Please follow these steps:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👥 Support

For issues, questions, or suggestions:
- Open an issue on GitHub
- Check existing documentation
- Review the troubleshooting section

## 🎉 Acknowledgments

- Spring Boot and Spring Framework teams
- OpenAI and LLM community
- Bootstrap for the responsive UI framework
- All contributors and users of SmartEdu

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
