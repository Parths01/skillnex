package com.learnova.config;

import com.learnova.model.*;
import com.learnova.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Profile("!prod")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final ClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ProctoringLogRepository proctoringLogRepository;
    private final DoubtRepository doubtRepository;
    private final NotificationRepository notificationRepository;
    private final ProgressTrackingRepository progressRepository;
    private final PasswordEncoder passwordEncoder;
    private final String configuredSeedPassword;

    public DataInitializer(UserRepository userRepository,
                           ClassRepository classRepository,
                           EnrollmentRepository enrollmentRepository,
                           SubjectRepository subjectRepository,
                           TopicRepository topicRepository,
                           QuizRepository quizRepository,
                           QuestionRepository questionRepository,
                           ExamRepository examRepository,
                           ExamAttemptRepository examAttemptRepository,
                           ProctoringLogRepository proctoringLogRepository,
                           DoubtRepository doubtRepository,
                           NotificationRepository notificationRepository,
                           ProgressTrackingRepository progressRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${SKILLNEX_DEV_SEED_PASSWORD:}") String configuredSeedPassword) {
        this.userRepository = userRepository;
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.examRepository = examRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.proctoringLogRepository = proctoringLogRepository;
        this.doubtRepository = doubtRepository;
        this.notificationRepository = notificationRepository;
        this.progressRepository = progressRepository;
        this.passwordEncoder = passwordEncoder;
        this.configuredSeedPassword = configuredSeedPassword;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Database already initialized. Skipping initial seed.");
            return;
        }

        log.info("Seeding synthetic local development and test data for Skillnex...");
        // This runner is excluded from production. Tests and local developers may
        // inject a unique password; otherwise seed inaccessible fixture passwords.
        byte[] random = new byte[24];
        new SecureRandom().nextBytes(random);
        String seedPassword = configuredSeedPassword.isBlank()
                ? Base64.getUrlEncoder().withoutPadding().encodeToString(random) : configuredSeedPassword;
        String encodedPass = passwordEncoder.encode(seedPassword);

        // 1. USERS
        userRepository.save(User.builder()
                .email("admin@skillnex.com").fullName("Skillnex Platform Admin")
                .role("admin").phone("9876543201").passwordHash(encodedPass).isActive(true).build());

        userRepository.save(User.builder()
                .email("admin@college.edu").fullName("College Administrator")
                .role("admin").phone("9876543202").passwordHash(encodedPass).isActive(true).build());

        User teacherAmit = userRepository.save(User.builder()
                .email("amit.teacher@skillnex.com").fullName("Amit Patil")
                .role("teacher").phone("9876543204").passwordHash(encodedPass).isActive(true).build());

        User teacherNeha = userRepository.save(User.builder()
                .email("neha.teacher@skillnex.com").fullName("Neha Joshi")
                .role("teacher").phone("9876543205").passwordHash(encodedPass).isActive(true).build());

        User teacherRohit = userRepository.save(User.builder()
                .email("rohit.teacher@skillnex.com").fullName("Rohit Kulkarni")
                .role("teacher").phone("9876543206").passwordHash(encodedPass).isActive(true).build());

        User teacherSneha = userRepository.save(User.builder()
                .email("sneha.teacher@skillnex.com").fullName("Sneha Deshmukh")
                .role("teacher").phone("9876543207").passwordHash(encodedPass).isActive(true).build());

        // Alias for easy testing
        userRepository.save(User.builder()
                .email("teacher@skillnex.com").fullName("Dr. Sarah Jenkins")
                .role("teacher").phone("9876543200").passwordHash(encodedPass).isActive(true).build());

        User student1 = userRepository.save(User.builder()
                .email("student1@gmail.com").fullName("Aarav Shah")
                .role("student").phone("9876543208").passwordHash(encodedPass).isActive(true).build());

        User student2 = userRepository.save(User.builder()
                .email("student2@gmail.com").fullName("Ishita Patil")
                .role("student").phone("9876543209").passwordHash(encodedPass).isActive(true).build());

        User student3 = userRepository.save(User.builder()
                .email("student3@gmail.com").fullName("Vihaan Joshi")
                .role("student").phone("9876543210").passwordHash(encodedPass).isActive(true).build());

        User student4 = userRepository.save(User.builder()
                .email("student4@gmail.com").fullName("Ananya Kulkarni")
                .role("student").phone("9876543211").passwordHash(encodedPass).isActive(true).build());

        User student5 = userRepository.save(User.builder()
                .email("student5@gmail.com").fullName("Aditya Deshmukh")
                .role("student").phone("9876543212").passwordHash(encodedPass).isActive(true).build());

        User student6 = userRepository.save(User.builder()
                .email("student6@gmail.com").fullName("Sara Khan")
                .role("student").phone("9876543213").passwordHash(encodedPass).isActive(true).build());

        User student7 = userRepository.save(User.builder()
                .email("student7@gmail.com").fullName("Kabir Joshi")
                .role("student").phone("9876543214").passwordHash(encodedPass).isActive(true).build());

        User student8 = userRepository.save(User.builder()
                .email("student8@gmail.com").fullName("Myra Sharma")
                .role("student").phone("9876543215").passwordHash(encodedPass).isActive(true).build());

        User studentSelf1 = userRepository.save(User.builder()
                .email("student9@gmail.com").fullName("Arjun Patil")
                .role("student").phone("9876543216").passwordHash(encodedPass).isActive(true).build());

        User studentSelf2 = userRepository.save(User.builder()
                .email("student10@gmail.com").fullName("Riya Mehta")
                .role("student").phone("9876543217").passwordHash(encodedPass).isActive(true).build());

        // Alias for easy testing
        User studentDemo = userRepository.save(User.builder()
                .email("student@skillnex.com").fullName("Alex Rivera")
                .role("student").phone("9876543299").passwordHash(encodedPass).isActive(true).build());

        // 2. CLASSES
        ClassEntity class10A = classRepository.save(ClassEntity.builder()
                .name("Class 10 - A").gradeLevel("10").academicYear("2026-27").build());

        ClassEntity class10B = classRepository.save(ClassEntity.builder()
                .name("Class 10 - B").gradeLevel("10").academicYear("2026-27").build());

        ClassEntity class9A = classRepository.save(ClassEntity.builder()
                .name("Class 9 - A").gradeLevel("9").academicYear("2026-27").build());

        // 3. SYNTHETIC ENROLLMENTS (non-production only)
        for (User learner : List.of(student1, student2, student3, student4, studentDemo)) {
            enrollmentRepository.save(Enrollment.builder().studentId(learner.getId()).classId(class10A.getId()).build());
        }
        for (User learner : List.of(student5, student6, student7, student8)) {
            enrollmentRepository.save(Enrollment.builder().studentId(learner.getId()).classId(class10B.getId()).build());
        }

        // 4. SUBJECTS
        Subject math = subjectRepository.save(Subject.builder()
                .name("Mathematics")
                .description("Core Mathematics for Class 10 covering Quadratic Equations, Polynomials, and Trigonometry.")
                .classId(class10A.getId())
                .teacherId(teacherAmit.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1635070041078-e363dbe005cb?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject science = subjectRepository.save(Subject.builder()
                .name("Science")
                .description("Physics, Chemistry and Biology fundamentals covering Chemical Reactions and Light Reflection.")
                .classId(class10A.getId())
                .teacherId(teacherNeha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1636466497217-26a8cbeaf0aa?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject english = subjectRepository.save(Subject.builder()
                .name("English")
                .description("English Grammar, Creative Writing, and Literary comprehension.")
                .classId(class10A.getId())
                .teacherId(teacherSneha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1457369804613-52c61a468e7d?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject cs = subjectRepository.save(Subject.builder()
                .name("Computer Science")
                .description("Programming fundamentals, Data Structures, Relational Databases, and Networking.")
                .classId(class10A.getId())
                .teacherId(teacherRohit.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject socialStudies = subjectRepository.save(Subject.builder()
                .name("Social Studies")
                .description("History, geography, civics, and economics through an applied learning approach.")
                .classId(class10A.getId())
                .teacherId(teacherSneha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1461360228754-6e81c478b882?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject hindi = subjectRepository.save(Subject.builder()
                .name("Hindi")
                .description("Hindi language, grammar, creative writing, and literary appreciation.")
                .classId(class10B.getId())
                .teacherId(teacherSneha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1519682337058-a94d519337bc?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject economics = subjectRepository.save(Subject.builder()
                .name("Economics")
                .description("Foundations of markets, money, trade, public finance, and financial literacy.")
                .classId(class10B.getId())
                .teacherId(teacherNeha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1559526324-593bc073d938?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject physics = subjectRepository.save(Subject.builder()
                .name("Physics")
                .description("Motion, force, energy, electricity, and practical problem-solving.")
                .classId(class10B.getId())
                .teacherId(teacherRohit.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1636466497217-26a8cbeaf0aa?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject environmentalScience = subjectRepository.save(Subject.builder()
                .name("Environmental Science")
                .description("Climate, ecosystems, sustainability, conservation, and responsible citizenship.")
                .classId(class9A.getId())
                .teacherId(teacherNeha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&w=600&q=80")
                .build());

        Subject artAndDesign = subjectRepository.save(Subject.builder()
                .name("Art & Design")
                .description("Visual communication, design principles, creative practice, and portfolio building.")
                .classId(class9A.getId())
                .teacherId(teacherSneha.getId())
                .thumbnailUrl("https://images.unsplash.com/photo-1549490349-8643362247b5?auto=format&fit=crop&w=600&q=80")
                .build());

        // 5. TOPICS
        Topic tReal = topicRepository.save(Topic.builder().subjectId(math.getId())
                .title("Real Numbers").description("Euclid division algorithm and fundamental theorem of arithmetic.").orderIndex(1).build());
        Topic tPoly = topicRepository.save(Topic.builder().subjectId(math.getId())
                .title("Polynomials").description("Zeros of polynomials and relationship between zeros and coefficients.").orderIndex(2).build());
        Topic tQuad = topicRepository.save(Topic.builder().subjectId(math.getId())
                .title("Quadratic Equations").description("Understanding standard forms, discriminant analysis, and quadratic formula.").orderIndex(3).build());
        Topic tAp = topicRepository.save(Topic.builder().subjectId(math.getId())
                .title("Arithmetic Progressions").description("Sequences and nth term formulas of arithmetic progressions.").orderIndex(4).build());

        Topic tChem = topicRepository.save(Topic.builder().subjectId(science.getId())
                .title("Chemical Reactions").description("Types of chemical reactions, balancing, and redox equations.").orderIndex(1).build());
        Topic tAcids = topicRepository.save(Topic.builder().subjectId(science.getId())
                .title("Acids, Bases and Salts").description("Properties, pH scale, and industrial applications of salts.").orderIndex(2).build());
        Topic tLight = topicRepository.save(Topic.builder().subjectId(science.getId())
                .title("Light: Reflection & Refraction").description("Reflection of light, spherical mirrors, Snell's law, and lenses.").orderIndex(3).build());

        Topic tGrammar = topicRepository.save(Topic.builder().subjectId(english.getId())
                .title("Grammar & Composition").description("Fundamental English grammar, tenses, and active/passive voice.").orderIndex(1).build());
        Topic tLit = topicRepository.save(Topic.builder().subjectId(english.getId())
                .title("Literature & Prose").description("Reading and understanding classic literary texts.").orderIndex(2).build());

        Topic tProg = topicRepository.save(Topic.builder().subjectId(cs.getId())
                .title("Programming Basics").description("Variables, data types, conditions, and loops.").orderIndex(1).build());
        Topic tDb = topicRepository.save(Topic.builder().subjectId(cs.getId())
                .title("Database Basics & SQL").description("Introduction to relational databases, tables, queries, and CRUD.").orderIndex(2).build());
        Topic tNet = topicRepository.save(Topic.builder().subjectId(cs.getId())
                .title("Computer Networks").description("OSI model, IP addressing, routers, and client-server architectures.").orderIndex(3).build());

        topicRepository.save(Topic.builder().subjectId(socialStudies.getId())
                .title("Civics and Governance").description("Institutions, democracy, rights, and responsibilities in society.").orderIndex(1).build());
        topicRepository.save(Topic.builder().subjectId(hindi.getId())
                .title("Language and Expression").description("Grammar, vocabulary, reading comprehension, and written expression.").orderIndex(1).build());
        topicRepository.save(Topic.builder().subjectId(economics.getId())
                .title("Markets and Money").description("Demand, supply, money, banking, and everyday financial decisions.").orderIndex(1).build());
        topicRepository.save(Topic.builder().subjectId(physics.getId())
                .title("Motion and Energy").description("Speed, acceleration, force, work, power, and conservation of energy.").orderIndex(1).build());
        topicRepository.save(Topic.builder().subjectId(environmentalScience.getId())
                .title("Ecosystems and Sustainability").description("Food webs, natural resources, climate change, and sustainable development.").orderIndex(1).build());
        topicRepository.save(Topic.builder().subjectId(artAndDesign.getId())
                .title("Design Principles").description("Color, composition, typography, visual hierarchy, and creative process.").orderIndex(1).build());

        // 6. QUIZZES & QUESTIONS
        Quiz quizQuad = quizRepository.save(Quiz.builder()
                .topicId(tQuad.getId()).title("Quadratic Equations Quiz").durationMinutes(15).totalMarks(5).createdBy(teacherAmit.getId()).isActive(true).build());

        questionRepository.save(Question.builder().quizId(quizQuad.getId())
                .questionText("What is the general form of a quadratic equation?")
                .optionA("ax + b = 0").optionB("ax² + bx + c = 0").optionC("ax³ + bx² + c = 0").optionD("a/x + b = 0").correctOption("B").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizQuad.getId())
                .questionText("What is the degree of a quadratic equation?")
                .optionA("1").optionB("2").optionC("3").optionD("4").correctOption("B").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizQuad.getId())
                .questionText("Which formula is used to find roots of a quadratic equation?")
                .optionA("x = b/a").optionB("x = -b/a").optionC("x = (-b ± √(b²-4ac))/2a").optionD("x = a/b").correctOption("C").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizQuad.getId())
                .questionText("If the discriminant is zero, the equation has:")
                .optionA("No roots").optionB("Two distinct roots").optionC("Two equal roots").optionD("Three roots").correctOption("C").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizQuad.getId())
                .questionText("The discriminant of ax² + bx + c = 0 is:")
                .optionA("a² - 4bc").optionB("b² - 4ac").optionC("c² - 4ab").optionD("a² + b²").correctOption("B").marks(1).build());

        Quiz quizReal = quizRepository.save(Quiz.builder()
                .topicId(tReal.getId()).title("Real Numbers Quiz").durationMinutes(10).totalMarks(5).createdBy(teacherAmit.getId()).isActive(true).build());

        questionRepository.save(Question.builder().quizId(quizReal.getId())
                .questionText("Which of the following is an irrational number?")
                .optionA("1/2").optionB("3").optionC("√2").optionD("0.25").correctOption("C").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizReal.getId())
                .questionText("Euclid's division algorithm is mainly used to find:")
                .optionA("LCM").optionB("HCF").optionC("Average").optionD("Percentage").correctOption("B").marks(1).build());

        Quiz quizChem = quizRepository.save(Quiz.builder()
                .topicId(tChem.getId()).title("Chemical Reactions Quiz").durationMinutes(15).totalMarks(5).createdBy(teacherNeha.getId()).isActive(true).build());

        questionRepository.save(Question.builder().quizId(quizChem.getId())
                .questionText("A reaction in which two substances combine to form one product is called:")
                .optionA("Decomposition").optionB("Combination").optionC("Displacement").optionD("Neutralisation").correctOption("B").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizChem.getId())
                .questionText("Acids generally have a pH:")
                .optionA("Greater than 7").optionB("Equal to 7").optionC("Less than 7").optionD("Exactly 14").correctOption("C").marks(1).build());

        Quiz quizProg = quizRepository.save(Quiz.builder()
                .topicId(tProg.getId()).title("Programming Basics Quiz").durationMinutes(15).totalMarks(5).createdBy(teacherRohit.getId()).isActive(true).build());

        questionRepository.save(Question.builder().quizId(quizProg.getId())
                .questionText("Which keyword is commonly used to declare a block-scoped variable in modern JavaScript?")
                .optionA("let").optionB("define").optionC("variable").optionD("dim").correctOption("A").marks(1).build());
        questionRepository.save(Question.builder().quizId(quizProg.getId())
                .questionText("Which data type represents true or false values?")
                .optionA("String").optionB("Boolean").optionC("Integer").optionD("Array").correctOption("B").marks(1).build());

        // 7. EXAMS & EXAM QUESTIONS
        Exam examMath = examRepository.save(Exam.builder()
                .subjectId(math.getId())
                .title("Mathematics Mid Term Examination")
                .description("Mid-term examination covering major mathematics topics: Real Numbers, Polynomials, and Quadratic Equations.")
                .durationMinutes(60)
                .totalMarks(50)
                .scheduledAt(null)
                .isProctored(true)
                .createdBy(teacherAmit.getId())
                .status("active")
                .build());

        questionRepository.save(Question.builder().examId(examMath.getId())
                .questionText("What is the discriminant of 2x² - 4x + 2 = 0?")
                .optionA("0").optionB("4").optionC("-4").optionD("16").correctOption("A").marks(10).build());
        questionRepository.save(Question.builder().examId(examMath.getId())
                .questionText("What are the roots of x² - 5x + 6 = 0?")
                .optionA("x = 2 and x = 3").optionB("x = -2 and x = -3").optionC("x = 1 and x = 6").optionD("x = -1 and x = 5").correctOption("A").marks(10).build());
        questionRepository.save(Question.builder().examId(examMath.getId())
                .questionText("What is the distance between the origin (0, 0) and the point (3, 4)?")
                .optionA("5").optionB("7").optionC("25").optionD("1").correctOption("A").marks(10).build());

        Exam examScience = examRepository.save(Exam.builder()
                .subjectId(science.getId())
                .title("Science Unit Test")
                .description("Assessment covering chemical reactions, pH levels, and light reflection.")
                .durationMinutes(45)
                .totalMarks(40)
                .scheduledAt(LocalDateTime.now().plusHours(2))
                .isProctored(true)
                .createdBy(teacherNeha.getId())
                .status("active")
                .build());

        questionRepository.save(Question.builder().examId(examScience.getId())
                .questionText("According to Ohm's Law, what is the relation between Voltage (V), Current (I), and Resistance (R)?")
                .optionA("V = I × R").optionB("V = I / R").optionC("V = R / I").optionD("V = I² × R").correctOption("A").marks(10).build());
        questionRepository.save(Question.builder().examId(examScience.getId())
                .questionText("What is the SI unit of electric current?")
                .optionA("Ampere (A)").optionB("Volt (V)").optionC("Ohm (Ω)").optionD("Watt (W)").correctOption("A").marks(10).build());

        Exam examCs = examRepository.save(Exam.builder()
                .subjectId(cs.getId())
                .title("Computer Science & Database Benchmark")
                .description("Programming, data structures, and relational database fundamentals assessment.")
                .durationMinutes(45)
                .totalMarks(40)
                .scheduledAt(LocalDateTime.now().plusHours(3))
                .isProctored(false)
                .createdBy(teacherRohit.getId())
                .status("active")
                .build());

        questionRepository.save(Question.builder().examId(examCs.getId())
                .questionText("What is the average time complexity of binary search on a sorted array?")
                .optionA("O(log n)").optionB("O(n)").optionC("O(1)").optionD("O(n log n)").correctOption("A").marks(10).build());
        questionRepository.save(Question.builder().examId(examCs.getId())
                .questionText("Which clause in SQL is used to filter records after grouping with GROUP BY?")
                .optionA("HAVING").optionB("WHERE").optionC("ORDER BY").optionD("LIMIT").correctOption("A").marks(10).build());

        // 8. EXAM ATTEMPTS & PROCTORING LOGS
        ExamAttempt attempt1 = examAttemptRepository.save(ExamAttempt.builder()
                .examId(examMath.getId())
                .studentId(student1.getId())
                .score(44)
                .startedAt(LocalDateTime.now().minusMinutes(50))
                .completedAt(LocalDateTime.now())
                .status("completed")
                .build());

        proctoringLogRepository.save(ProctoringLog.builder()
                .examAttemptId(attempt1.getId())
                .studentId(student1.getId())
                .violationType("tab_switch")
                .violationMessage("Student switched browser tab during examination.")
                .warningCount(1)
                .snapshotUrl("https://example.com/snapshots/12001.jpg")
                .loggedAt(LocalDateTime.now().minusMinutes(30))
                .build());

        ExamAttempt attempt2 = examAttemptRepository.save(ExamAttempt.builder()
                .examId(examMath.getId())
                .studentId(studentDemo.getId())
                .score(47)
                .startedAt(LocalDateTime.now().minusHours(1))
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .status("completed")
                .build());

        // 9. DOUBTS
        doubtRepository.save(Doubt.builder()
                .studentId(student1.getId())
                .subjectId(math.getId())
                .subjectName("Mathematics")
                .question("How do I solve a quadratic equation using the quadratic formula?")
                .aiAnswer("To solve $ax^2 + bx + c = 0$ using the quadratic formula:\n1. Identify coefficients $a$, $b$, and $c$.\n2. Calculate discriminant $D = b^2 - 4ac$.\n3. Apply $x = \\frac{-b \\pm \\sqrt{D}}{2a}$.")
                .teacherAnswer("Correct. Remember to first check if $D \\ge 0$ for real roots.")
                .status("answered")
                .build());

        doubtRepository.save(Doubt.builder()
                .studentId(student2.getId())
                .subjectId(science.getId())
                .subjectName("Science")
                .question("What is the difference between combination and decomposition reactions?")
                .aiAnswer("Combination reactions combine multiple reactants into one product (e.g. $A + B \\rightarrow AB$). Decomposition reactions break down a single compound into multiple simpler substances (e.g. $AB \\rightarrow A + B$).")
                .status("open")
                .build());

        doubtRepository.save(Doubt.builder()
                .studentId(studentDemo.getId())
                .subjectId(cs.getId())
                .subjectName("Computer Science")
                .question("What is the difference between == and === in JavaScript?")
                .aiAnswer("`==` performs loose equality with automatic type coercion, whereas `===` performs strict equality checking both value and data type without coercion.")
                .teacherAnswer("Good question! Always default to using `===` in modern JavaScript.")
                .status("answered")
                .build());

        // 10. NOTIFICATIONS
        notificationRepository.save(Notification.builder()
                .userId(student1.getId())
                .title("Exam Scheduled")
                .message("Your Mathematics Mid Term Examination is scheduled for today.")
                .type("exam")
                .isRead(false)
                .build());

        notificationRepository.save(Notification.builder()
                .userId(studentDemo.getId())
                .title("Exam Result: Mathematics Mid Term")
                .message("Your Mathematics Mid Term score is 47/50. Great work!")
                .type("result")
                .isRead(false)
                .build());

        notificationRepository.save(Notification.builder()
                .userId(studentDemo.getId())
                .title("Doubt Answered")
                .message("Your teacher Rohit Kulkarni has answered your doubt regarding JavaScript equality.")
                .type("reminder")
                .isRead(false)
                .build());

        // 11. PROGRESS TRACKING
        progressRepository.save(ProgressTracking.builder()
                .studentId(studentDemo.getId())
                .subjectId(math.getId())
                .topicsCompleted(3)
                .totalTopics(4)
                .completionPercentage(75.0)
                .lastStudiedAt(LocalDateTime.now())
                .build());

        progressRepository.save(ProgressTracking.builder()
                .studentId(studentDemo.getId())
                .subjectId(science.getId())
                .topicsCompleted(2)
                .totalTopics(3)
                .completionPercentage(66.67)
                .lastStudiedAt(LocalDateTime.now().minusDays(1))
                .build());

        progressRepository.save(ProgressTracking.builder()
                .studentId(studentDemo.getId())
                .subjectId(cs.getId())
                .topicsCompleted(2)
                .totalTopics(3)
                .completionPercentage(66.67)
                .lastStudiedAt(LocalDateTime.now().minusDays(2))
                .build());

        progressRepository.save(ProgressTracking.builder()
                .studentId(student1.getId())
                .subjectId(math.getId())
                .topicsCompleted(3)
                .totalTopics(4)
                .completionPercentage(75.0)
                .lastStudiedAt(LocalDateTime.now())
                .build());

        log.info("✅ Skillnex complete production-ready database successfully seeded!");
    }
}
