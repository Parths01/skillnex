package com.learnova.config;

import com.learnova.model.*;
import com.learnova.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final SchoolRepository schoolRepository;
    private final ClassRepository classRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final DoubtRepository doubtRepository;
    private final NotificationRepository notificationRepository;
    private final ProgressTrackingRepository progressRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           SchoolRepository schoolRepository,
                           ClassRepository classRepository,
                           SubjectRepository subjectRepository,
                           TopicRepository topicRepository,
                           QuizRepository quizRepository,
                           QuestionRepository questionRepository,
                           ExamRepository examRepository,
                           DoubtRepository doubtRepository,
                           NotificationRepository notificationRepository,
                           ProgressTrackingRepository progressRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.schoolRepository = schoolRepository;
        this.classRepository = classRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.examRepository = examRepository;
        this.doubtRepository = doubtRepository;
        this.notificationRepository = notificationRepository;
        this.progressRepository = progressRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Database already seeded. Skipping initial data load.");
            return;
        }

        log.info("Seeding initial demo data for Skillnex platform...");

        // 1. Users
        String encodedPass = passwordEncoder.encode("Parth123");

        User admin = userRepository.save(User.builder()
                .email("admin@skillnex.com")
                .fullName("Platform Administrator")
                .role("platform_admin")
                .passwordHash(encodedPass)
                .isActive(true)
                .build());

        User teacher = userRepository.save(User.builder()
                .email("teacher@skillnex.com")
                .fullName("Dr. Sarah Jenkins")
                .role("teacher")
                .passwordHash(encodedPass)
                .isActive(true)
                .build());

        User student = userRepository.save(User.builder()
                .email("student@skillnex.com")
                .fullName("Alex Rivera")
                .role("student_self")
                .passwordHash(encodedPass)
                .isActive(true)
                .build());

        User studentSchool = userRepository.save(User.builder()
                .email("student.school@skillnex.com")
                .fullName("Maya Patel")
                .role("student_school")
                .passwordHash(encodedPass)
                .isActive(true)
                .build());

        // 2. School & Classes
        School school = schoolRepository.save(School.builder()
                .name("Skillnex International Academy")
                .email("contact@skillnex-academy.edu")
                .address("100 Innovation Boulevard, Tech City")
                .phone("+1 (555) 019-2834")
                .adminId(admin.getId())
                .isActive(true)
                .build());

        ClassEntity class10 = classRepository.save(ClassEntity.builder()
                .schoolId(school.getId())
                .name("Class 10 - STEM Excellence")
                .gradeLevel("Class 10")
                .academicYear("2026-2027")
                .build());

        ClassEntity csYear1 = classRepository.save(ClassEntity.builder()
                .schoolId(school.getId())
                .name("Computer Science - Year 1")
                .gradeLevel("Undergraduate")
                .academicYear("2026-2027")
                .build());

        // 3. Subjects & Topics
        // Subject 1: Mathematics
        Subject math = subjectRepository.save(Subject.builder()
                .name("Mathematics")
                .description("Master quadratic equations, trigonometry, calculus foundations, and probability with interactive AI step-by-step guidance.")
                .classId(class10.getId())
                .teacherId(teacher.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1635070041078-e363dbe005cb?auto=format&fit=crop&w=600&q=80")
                .build());

        Topic tMath1 = topicRepository.save(Topic.builder()
                .subjectId(math.getId())
                .title("Quadratic Equations")
                .description("Understanding standard forms, discriminant analysis, factoring, and quadratic formula.")
                .orderIndex(1)
                .build());

        Topic tMath2 = topicRepository.save(Topic.builder()
                .subjectId(math.getId())
                .title("Trigonometric Ratios & Identities")
                .description("Sine, cosine, tangent relations, Pythagorean identities, and angle calculations.")
                .orderIndex(2)
                .build());

        Topic tMath3 = topicRepository.save(Topic.builder()
                .subjectId(math.getId())
                .title("Coordinate Geometry")
                .description("Distance formula, section formula, and area of triangles on Cartesian planes.")
                .orderIndex(3)
                .build());

        Topic tMath4 = topicRepository.save(Topic.builder()
                .subjectId(math.getId())
                .title("Probability & Statistics")
                .description("Theoretical vs experimental probability, mean, median, and standard deviation.")
                .orderIndex(4)
                .build());

        // Subject 2: Physics
        Subject physics = subjectRepository.save(Subject.builder()
                .name("Physics")
                .description("Explore mechanics, optics, electricity, and magnetism with intuitive visual demonstrations and AI notes.")
                .classId(class10.getId())
                .teacherId(teacher.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1636466497217-26a8cbeaf0aa?auto=format&fit=crop&w=600&q=80")
                .build());

        Topic tPhys1 = topicRepository.save(Topic.builder()
                .subjectId(physics.getId())
                .title("Light: Reflection & Refraction")
                .description("Laws of reflection, spherical mirrors, Snell's law, and lens formulas.")
                .orderIndex(1)
                .build());

        Topic tPhys2 = topicRepository.save(Topic.builder()
                .subjectId(physics.getId())
                .title("Electricity & Circuit Laws")
                .description("Ohm's law, series/parallel combinations, electrical power, and Joule heating.")
                .orderIndex(2)
                .build());

        Topic tPhys3 = topicRepository.save(Topic.builder()
                .subjectId(physics.getId())
                .title("Magnetic Effects of Current")
                .description("Magnetic field lines, right-hand thumb rule, solenoid, and electromagnetic induction.")
                .orderIndex(3)
                .build());

        // Subject 3: Computer Science
        Subject cs = subjectRepository.save(Subject.builder()
                .name("Computer Science & Algorithms")
                .description("Core programming fundamentals, data structures, algorithm complexity, and database engineering.")
                .classId(csYear1.getId())
                .teacherId(teacher.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?auto=format&fit=crop&w=600&q=80")
                .build());

        Topic tCs1 = topicRepository.save(Topic.builder()
                .subjectId(cs.getId())
                .title("Data Structures: Arrays & Linked Lists")
                .description("Memory layouts, pointer manipulation, singly vs doubly linked lists, and time complexity.")
                .orderIndex(1)
                .build());

        Topic tCs2 = topicRepository.save(Topic.builder()
                .subjectId(cs.getId())
                .title("Object-Oriented Programming Principles")
                .description("Encapsulation, Inheritance, Polymorphism, and Abstraction with clean design patterns.")
                .orderIndex(2)
                .build());

        Topic tCs3 = topicRepository.save(Topic.builder()
                .subjectId(cs.getId())
                .title("Relational Databases & SQL")
                .description("Normalization, ACID transactions, indexing strategies, and relational algebra.")
                .orderIndex(3)
                .build());

        // 4. Quizzes & Questions
        Quiz quizMath = quizRepository.save(Quiz.builder()
                .topicId(tMath1.getId())
                .title("Quadratic Equations Quick Check")
                .durationMinutes(15)
                .totalMarks(10)
                .createdBy(teacher.getId())
                .isActive(true)
                .build());

        questionRepository.save(Question.builder()
                .quizId(quizMath.getId())
                .questionText("What is the discriminant of the quadratic equation 2x² - 4x + 2 = 0?")
                .optionA("0")
                .optionB("4")
                .optionC("-4")
                .optionD("16")
                .correctOption("A")
                .marks(5)
                .build());

        questionRepository.save(Question.builder()
                .quizId(quizMath.getId())
                .questionText("If the roots of ax² + bx + c = 0 are real and equal, what is the value of b² - 4ac?")
                .optionA("Greater than 0")
                .optionB("Equal to 0")
                .optionC("Less than 0")
                .optionD("Undefined")
                .correctOption("B")
                .marks(5)
                .build());

        Quiz quizPhys = quizRepository.save(Quiz.builder()
                .topicId(tPhys1.getId())
                .title("Optics & Refraction Concept Quiz")
                .durationMinutes(15)
                .totalMarks(10)
                .createdBy(teacher.getId())
                .isActive(true)
                .build());

        questionRepository.save(Question.builder()
                .quizId(quizPhys.getId())
                .questionText("Which lens is known as a converging lens?")
                .optionA("Convex Lens")
                .optionB("Concave Lens")
                .optionC("Cylindrical Lens")
                .optionD("Plano-concave Lens")
                .correctOption("A")
                .marks(5)
                .build());

        questionRepository.save(Question.builder()
                .quizId(quizPhys.getId())
                .questionText("What is the speed of light in a vacuum?")
                .optionA("3 × 10⁸ m/s")
                .optionB("3 × 10⁶ m/s")
                .optionC("3 × 10¹⁰ m/s")
                .optionD("3 × 10⁴ m/s")
                .correctOption("A")
                .marks(5)
                .build());

        // 5. Proctored Exams
        Exam examMath = examRepository.save(Exam.builder()
                .subjectId(math.getId())
                .title("Class 10 Mathematics Mid-Term Exam")
                .description("Official AI-Proctored assessment covering Quadratic Equations, Trigonometry, and Coordinate Geometry.")
                .durationMinutes(45)
                .totalMarks(30)
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .isProctored(true)
                .status("active")
                .createdBy(teacher.getId())
                .build());

        questionRepository.save(Question.builder()
                .examId(examMath.getId())
                .questionText("What are the roots of the equation x² - 5x + 6 = 0?")
                .optionA("x = 2 and x = 3")
                .optionB("x = -2 and x = -3")
                .optionC("x = 1 and x = 6")
                .optionD("x = -1 and x = 5")
                .correctOption("A")
                .marks(10)
                .build());

        questionRepository.save(Question.builder()
                .examId(examMath.getId())
                .questionText("If sin(θ) = 3/5, what is the value of cos(θ) for an acute angle θ?")
                .optionA("4/5")
                .optionB("5/4")
                .optionC("3/4")
                .optionD("1/2")
                .correctOption("A")
                .marks(10)
                .build());

        questionRepository.save(Question.builder()
                .examId(examMath.getId())
                .questionText("What is the distance between the points (0, 0) and (3, 4)?")
                .optionA("5")
                .optionB("7")
                .optionC("25")
                .optionD("1")
                .correctOption("A")
                .marks(10)
                .build());

        Exam examPhysics = examRepository.save(Exam.builder()
                .subjectId(physics.getId())
                .title("Physics Optics & Circuits Comprehensive Test")
                .description("Proctored exam assessing laws of refraction, electrical circuits, and magnetic induction.")
                .durationMinutes(30)
                .totalMarks(20)
                .scheduledAt(LocalDateTime.now().plusHours(2))
                .isProctored(true)
                .status("active")
                .createdBy(teacher.getId())
                .build());

        questionRepository.save(Question.builder()
                .examId(examPhysics.getId())
                .questionText("According to Ohm's Law, what is the relation between Voltage (V), Current (I), and Resistance (R)?")
                .optionA("V = I × R")
                .optionB("V = I / R")
                .optionC("V = R / I")
                .optionD("V = I² × R")
                .correctOption("A")
                .marks(10)
                .build());

        questionRepository.save(Question.builder()
                .examId(examPhysics.getId())
                .questionText("What is the SI unit of electric current?")
                .optionA("Ampere (A)")
                .optionB("Volt (V)")
                .optionC("Ohm (Ω)")
                .optionD("Watt (W)")
                .correctOption("A")
                .marks(10)
                .build());

        Exam examCs = examRepository.save(Exam.builder()
                .subjectId(cs.getId())
                .title("Computer Science DSA Benchmark")
                .description("Standard assessment covering array operations, pointers, and object-oriented principles.")
                .durationMinutes(40)
                .totalMarks(20)
                .scheduledAt(LocalDateTime.now().plusHours(4))
                .isProctored(false)
                .status("active")
                .createdBy(teacher.getId())
                .build());

        questionRepository.save(Question.builder()
                .examId(examCs.getId())
                .questionText("What is the average time complexity of searching an element in a balanced Binary Search Tree (BST)?")
                .optionA("O(log n)")
                .optionB("O(n)")
                .optionC("O(1)")
                .optionD("O(n log n)")
                .correctOption("A")
                .marks(10)
                .build());

        questionRepository.save(Question.builder()
                .examId(examCs.getId())
                .questionText("Which OOP principle restricts direct access to some of an object's components?")
                .optionA("Encapsulation")
                .optionB("Polymorphism")
                .optionC("Inheritance")
                .optionD("Recursion")
                .correctOption("A")
                .marks(10)
                .build());

        // 6. Doubts
        doubtRepository.save(Doubt.builder()
                .studentId(student.getId())
                .subjectId(math.getId())
                .subjectName("Mathematics")
                .question("How do I find the vertex of a parabola for y = ax² + bx + c?")
                .aiAnswer("To find the vertex $(h, k)$ of a parabola $y = ax^2 + bx + c$:\n1. Compute the x-coordinate: $h = -\\frac{b}{2a}$\n2. Substitute $h$ into the equation to find the y-coordinate: $k = y(h) = a h^2 + b h + c$\n\nThe point $\\left(-\\frac{b}{2a}, c - \\frac{b^2}{4a}\\right)$ is the vertex!")
                .status("answered")
                .build());

        // 7. Notifications
        notificationRepository.save(Notification.builder()
                .userId(student.getId())
                .title("Upcoming Exam: Class 10 Mathematics Mid-Term")
                .message("Your AI-proctored Mathematics exam is scheduled. Please test your webcam before starting.")
                .type("exam")
                .isRead(false)
                .build());

        notificationRepository.save(Notification.builder()
                .userId(student.getId())
                .title("New AI Study Notes Available")
                .message("Study notes for Quadratic Equations have been generated and are ready in your dashboard.")
                .type("reminder")
                .isRead(false)
                .build());

        // 8. Progress Tracking
        progressRepository.save(ProgressTracking.builder()
                .studentId(student.getId())
                .subjectId(math.getId())
                .topicsCompleted(2)
                .totalTopics(4)
                .completionPercentage(50.0)
                .lastStudiedAt(LocalDateTime.now())
                .build());

        progressRepository.save(ProgressTracking.builder()
                .studentId(student.getId())
                .subjectId(physics.getId())
                .topicsCompleted(1)
                .totalTopics(3)
                .completionPercentage(33.33)
                .lastStudiedAt(LocalDateTime.now().minusDays(1))
                .build());

        progressRepository.save(ProgressTracking.builder()
                .studentId(student.getId())
                .subjectId(cs.getId())
                .topicsCompleted(1)
                .totalTopics(3)
                .completionPercentage(33.33)
                .lastStudiedAt(LocalDateTime.now().minusDays(2))
                .build());

        log.info("✅ Skillnex initial demo data successfully seeded!");
    }
}
