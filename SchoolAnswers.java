
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class SchoolAnswers {

    private static final Pattern EMAIL = Pattern.compile(
        "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
    );

    // Associate academic subjects with school departments.
    private static final Map<String, String> DEPARTMENTS =
        Map.ofEntries(

            Map.entry("physics", "SCIENCE"),
            Map.entry("chemistry", "SCIENCE"),
            Map.entry("biology", "SCIENCE"),
            Map.entry("science", "SCIENCE"),

            Map.entry("computer science", "MATHEMATICS"),
            Map.entry("math", "MATHEMATICS"),

            Map.entry("english", "ENGLISH / ELA"),
            Map.entry("history", "SOCIAL STUDIES"),
            Map.entry("business", "BUSINESS"),

            Map.entry("french", "WORLD LANGUAGES"),
            Map.entry("spanish", "WORLD LANGUAGES"),
            Map.entry("italian", "WORLD LANGUAGES"),
            Map.entry("languages", "WORLD LANGUAGES"),

            Map.entry("art", "ART"),
            Map.entry("music", "MUSIC"),

            Map.entry(
                "physical education",
                "HEALTH AND PHYSICAL EDUCATION"
            ),

            Map.entry("njrotc", "NJROTC")
        );

    // Store staff information.
    private record Staff(
        String name,
        String department,
        String role,
        String email
    ) {}

    // Store verified course assignments.
    private record Assignment(
        String course,
        String teacher
    ) {}

    // Normalize input.
    static String normalize(String s) {

        return s.toLowerCase(Locale.ROOT)
            .replaceAll("['’]", "")
            .replaceAll("[^a-z0-9]+", " ")
            .strip();
    }

    // Check whether a word or phrase is present.
    private static boolean has(String s, String phrase) {

        return (" " + normalize(s) + " ")
            .contains(" " + normalize(phrase) + " ");
    }

    // Read a school information file.
    private static List<String> read(String file)
            throws Exception {

        Path path = Path.of("database", file);

        return Files.isRegularFile(path)
            ? Files.readAllLines(path)
            : List.of();
    }

    // Convert a staff entry into structured information.
    private static Staff parseStaff(
            String line, String department) {

        String[] f = line.split("\\|", -1);

        String name = f[0].strip();

        if (!name.matches("[\\p{L} .’'\\-]+")
                || !name.contains(" ")) {

            return null;
        }

        List<String> roles = new ArrayList<>();

        String email = "";

        for (int i = 1; i < f.length; i++) {

            String field = f[i].strip();

            Matcher m = EMAIL.matcher(field);

            if (m.find()) {

                email = m.group();

            } else if (!field.isBlank()) {

                roles.add(field);
            }
        }

        return new Staff(
            name,
            department,
            String.join("; ", roles),
            email
        );
    }

    // Load teachers and preserve department information.
    private static List<Staff> staff()
            throws Exception {

        List<Staff> result = new ArrayList<>();

        String department = "";

        for (String raw : read("teachers.txt")) {

            String line = raw.strip();

            // Identify department headings.
            if (line.equals(
                    line.toUpperCase(Locale.ROOT))
                    && !line.contains("|")
                    && line.matches(".*[A-Z].*")) {

                department = line;
                continue;
            }

            if (line.isBlank()
                    || line.startsWith("Source:")
                    || line.startsWith("http")
                    || line.startsWith("#")
                    || line.contains(":")) {

                continue;
            }

            if (!DEPARTMENTS.containsValue(department))
                continue;

            Staff s = parseStaff(line, department);

            if (s != null)
                result.add(s);
        }

        return result;
    }

    // Load confirmed teacher-to-course assignments.
    private static List<Assignment> assignments()
            throws Exception {

        Set<Assignment> result = new LinkedHashSet<>();

        for (String raw : read("course_assignments.txt")) {

            if (raw.isBlank()
                    || raw.strip().startsWith("#")) {

                continue;
            }

            String[] f = raw.split("\\|", -1);

            if (f.length == 2
                    && !f[0].isBlank()
                    && !f[1].isBlank()) {

                result.add(

                    new Assignment(
                        f[0].strip(),
                        f[1].strip()
                    )
                );
            }
        }

        return new ArrayList<>(result);
    }

    // Identify the subject associated with a question.
    private static String subject(String text) {

        String q = normalize(text);

        if (q.matches(

            ".*\\b(computer science|coding|programming|java|"
            + "cybersecurity|cs|software design)\\b.*"

        )) {

            return "computer science";
        }

        if (has(q, "naval science") || has(q, "njrotc"))
            return "njrotc";

        if (has(q, "physics"))
            return "physics";

        if (has(q, "chemistry"))
            return "chemistry";

        if (has(q, "biology"))
            return "biology";

        if (q.matches(
            ".*\\b(science|environmental systems)\\b.*"
        )) {

            return "science";
        }

        if (q.matches(

            ".*\\b(math|mathematics|algebra|geometry|"
            + "calculus|statistics)\\b.*"

        )) {

            return "math";
        }

        if (q.matches(
            ".*\\b(english|literature|language arts)\\b.*"
        )) {

            return "english";
        }

        if (q.matches(

            ".*\\b(history|social studies|civics|"
            + "government|global politics)\\b.*"

        )) {

            return "history";
        }

        if (q.matches(

            ".*\\b(business|finance|"
            + "entrepreneurship|accounting)\\b.*"

        )) {

            return "business";
        }

        for (String s : List.of(
                "french", "spanish", "italian")) {

            if (has(q, s)) return s;
        }

        if (has(q, "world languages"))
            return "languages";

        if (q.matches(
            ".*\\b(art|arts|drawing|painting|film)\\b.*"
        )) {

            return "art";
        }

        if (q.matches(
            ".*\\b(music|band|choir|orchestra)\\b.*"
        )) {

            return "music";
        }

        if (q.matches(
            ".*\\b(health|physical education|pe)\\b.*"
        )) {

            return "physical education";
        }

        if (q.matches(
            ".*\\b(njrotc|naval science)\\b.*"
        )) {

            return "njrotc";
        }

        return "";
    }

    // Find all confirmed courses taught by a specific teacher.
    private static String coursesFor(
            String name,
            List<Assignment> assignments) {

        return String.join(

            ", ",

            assignments.stream()

                .filter(a ->
                    normalize(a.teacher())
                        .equals(normalize(name))
                )

                .map(Assignment::course)

                .distinct()

                .toList()
        );
    }

    // Format a teacher's name, courses and contact information.
    private static String personLine(

            String name,
            List<Staff> staff,
            List<Assignment> assignments,
            boolean details) {

        String courses = coursesFor(name, assignments);

        Optional<Staff> match = staff.stream()

            .filter(s ->
                normalize(s.name())
                    .equals(normalize(name))
            )

            .findFirst();

        String line = name;

        if (!courses.isBlank()) {

            line += " — " + courses;
        }

        if (details && match.isPresent()) {

            Staff s = match.get();

            if (!s.role().isBlank())
                line += " — " + s.role();

            if (!s.email().isBlank())
                line += "\n  Email: " + s.email();
        }

        return line;
    }

    // COURSE-TO-TEACHER SEARCH

    public static String courseTeachers(String question)
            throws Exception {

        String q = normalize(question);

        Matcher m = Pattern.compile(

            "^(?:who teaches|who teach|who is teaching|"
            + "who is the teacher (?:for|of|in)|"
            + "who are the teachers (?:for|of|in)) (.+)$"

        ).matcher(q);

        if (!m.matches()) {

            m = Pattern.compile(

                "^who (?:is|are) (?:the )?(.+) teachers?$"

            ).matcher(q);

            if (!m.matches())
                return "";
        }

        String course = m.group(1)

            .replaceFirst("^(?:the )", "")

            .replaceFirst(
                " (?:at bmhs|at school|this year)$", ""
            )

            .replaceFirst(
                " (?:class|course|classes|courses)$", ""
            );

        List<Assignment> assignments = assignments();

        List<Staff> staff = staff();

        Set<String> exact = new LinkedHashSet<>();

        // STEP 1: Search for confirmed course assignments.
        for (Assignment a : assignments) {

            if (normalize(a.course()).equals(course)) {

                exact.add(a.teacher());
            }
        }

        List<String> lines = new ArrayList<>();

        if (!exact.isEmpty()) {

            for (String name : exact) {

                lines.add(
                    "- " + personLine(
                        name, staff, assignments, true
                    )
                );
            }

            return "Teachers assigned to "
                + course.toUpperCase(Locale.ROOT)
                + ":\n"
                + String.join("\n", lines);
        }

        // STEP 2: Search for teachers of related subjects.
        String subject = subject(course);

        String department = DEPARTMENTS.get(subject);

        Set<String> related = new LinkedHashSet<>();

        if (!subject.isBlank()) {

            for (Assignment a : assignments) {

                if (subject(a.course()).equals(subject)) {

                    related.add(a.teacher());
                }
            }

            // Only use explicit teaching subject descriptions.
            // Do not assume department leaders teach a course.
            for (Staff s : staff) {

                String role = normalize(s.role());

                if (role.equals(subject)

                        || has(role, subject + " teacher")

                        || has(role, subject + " instructor")

                        || role.startsWith(subject + " and ")) {

                    related.add(s.name());
                }
            }
        }

        if (!related.isEmpty()) {

            for (String name : related) {

                lines.add(

                    "- " + personLine(
                        name, staff, assignments, true
                    )
                );
            }

            return "PARTIAL: Staff associated with "
                + subject + ":\n"

                + String.join("\n", lines)

                + "\nI can't confirm the exact class assignment.";
        }

        // STEP 3: Provide relevant department faculty.
        if (department != null) {

            Set<String> names = new LinkedHashSet<>();

            for (Staff s : staff) {

                if (s.department().equals(department)) {

                    names.add(s.name());
                }
            }

            for (String name : names) {

                lines.add(

                    "- " + personLine(
                        name, staff, assignments, false
                    )
                );
            }

            if (!lines.isEmpty()) {

                return "PARTIAL: I can't confirm the exact "
                    + "class assignment. The following staff "
                    + "are listed in the "

                    + department.toLowerCase(Locale.ROOT)

                    + " department (not necessarily teachers "
                    + "of this course):\n"

                    + String.join("\n", lines);
            }
        }

        // STEP 4: Redirect the user to an appropriate contact.
        return "UNKNOWN: I can't confirm "
            + "the teacher for that course.";
    }

    // SPECIFIC TEACHER QUESTIONS

    public static String namedTeacher(
            String knowledge, String question)
            throws Exception {

        Set<String> result = new LinkedHashSet<>();

        List<Assignment> assignments = assignments();

        boolean emailOnly =
            has(question, "email")
            && !has(question, "teach");

        boolean teaches = normalize(question).matches(

            ".*\\b(teach|teaches|teaching|"
            + "class|classes|courses)\\b.*"
        );

        boolean incomplete = false;

        for (String line : knowledge.lines().toList()) {

            if (!line.startsWith("[teachers.txt"))
                continue;

            int end = line.indexOf(']');

            if (end < 0)
                continue;

            String dept = line.substring(0, end)

                .replaceFirst(
                    "^\\[teachers\\.txt\\s*/?\\s*", ""
                );

            Staff s = parseStaff(

                line.substring(end + 1).strip(),

                dept
            );

            if (s == null)
                continue;

            String courses = coursesFor(
                s.name(), assignments
            );

            String answer = s.name();

            if (!emailOnly) {

                if (!dept.isBlank()) {

                    answer += " — "
                        + dept.toLowerCase(Locale.ROOT)
                        + " department";
                }

                if (!s.role().isBlank()) {

                    answer += "\nRole: " + s.role();
                }

                if (!courses.isBlank()) {

                    answer += "\nCourses: " + courses;

                } else if (teaches) {

                    answer += "\nI can't confirm "
                        + "individual class assignments.";

                    incomplete = true;
                }
            }

            if (!s.email().isBlank()) {

                answer += "\nEmail: " + s.email();

            } else if (emailOnly) {

                answer += "\nI can't confirm an email address.";

                incomplete = true;
            }

            result.add(answer);
        }

        if (result.isEmpty())
            return "";

        return (incomplete ? "PARTIAL: " : "")
            + String.join("\n\n", result);
    }

    // IB COURSE LIST

    public static String ibCourses(String question)
            throws Exception {

        String q = normalize(question);

        if (!(has(q, "ib")
                || has(q, "international baccalaureate"))

                || !q.matches(
                    ".*\\b(class|classes|course|courses|subjects)\\b.*"
                )

                || !q.matches(
                    ".*\\b(what|which|list|show)\\b.*"
                )) {

            return "";
        }

        // Distinguish general IB course lists from specific questions.
        String remainder = q.replaceAll(

            "\\b(what|which|list|show|me|the|all|ib|"
            + "international|baccalaureate|dp|class|classes|"
            + "course|courses|subjects|are|is|there|"
            + "offered|offer|available|at|bmhs|school|"
            + "do|does|you|we|have|can|i|take|"
            + "currently|current|brien|mcmahon|high)\\b",

            ""

        ).strip();

        if (!remainder.isEmpty())
            return "";

        boolean collecting = false;

        Set<String> subjects = new LinkedHashSet<>();

        for (String raw : read("classes.txt")) {

            String line = raw.strip();

            if (line.startsWith(
                    "IB directory currently lists registrations")) {

                collecting = true;
                continue;
            }

            if (!collecting)
                continue;

            if (line.isBlank()
                    || line.startsWith("Source:")) {

                break;
            }

            // Exclude core projects from the subject list.
            if (!line.startsWith("Reflective Project")
                    && !line.startsWith("Personal Project")) {

                subjects.add(line);
            }
        }

        if (subjects.isEmpty()) {

            return "UNKNOWN: I can't confirm "
                + "the current IB course list.";
        }

        return "PARTIAL: The IB directory lists "
            + "these subjects for BMHS:\n- "

            + String.join("\n- ", subjects)

            + "\nCurrent on-campus availability may vary.";
    }

    // CONTACT REFERRALS

    public static String referral(String question)
            throws Exception {

        String q = question;

        String subject = subject(question);

        // Route academic questions appropriately when a
        // dedicated department contact is unavailable.
        if (Set.of(

                "computer science",
                "math",
                "spanish",
                "french",
                "italian",
                "languages",
                "business",
                "njrotc"

            ).contains(subject)

            && !has(q, "club")

            && !has(q, "ib")

            && normalize(q).matches(

                ".*\\b(teach|teaches|teacher|teachers|"
                + "course|courses|class|classes|"
                + "subject|subjects)\\b.*"
            )) {

            q = "course selection counseling";
        }

        return Database.contactReferral(q)

            .replace(

                "\n\nThese are published school contacts; "
                + "confirm current assignments with BMHS.",

                ""
            )

            .strip();
    }
}