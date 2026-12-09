
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

public class Database {

    // Common words ignored during searches.
    private static final Set<String> STOP = Set.of(
        "who", "what", "when", "where", "why", "how",
        "is", "are", "was", "were", "the", "a", "an",
        "of", "in", "at", "to", "does", "do", "did",
        "me", "tell", "about", "mr", "ms", "mrs",
        "miss", "dr", "bmhs", "school", "and", "can",
        "i", "you", "s", "please", "it", "he", "she",
        "they", "her", "his", "their", "them", "that",
        "this", "for", "on", "be", "have", "has",
        "any", "good", "next", "my", "us", "all",
        "against", "versus", "vs", "offered", "offer",
        "join", "available", "will", "our"
    );

    private static final Pattern TITLE = Pattern.compile(
        "\\b(?:mr|ms|mrs|miss|dr) ([a-z]+)\\b"
    );

    // Database record.
    private record Entry(
        String file,
        String section,
        String text
    ) {
        String display() {
            return "[" + file
                + (section.isEmpty() ? "" : " / " + section)
                + "] " + text;
        }
    }

    private record Match(Entry entry, double score) {}

    private record BreakDate(
        LocalDate start,
        LocalDate end,
        String name
    ) {}

    private record Contact(
        String category,
        String aliases,
        String name,
        String role,
        String details
    ) {
        String display() {
            return name + " — " + role
                + "\nContact: " + details;
        }
    }

    // Normalize capitalization and punctuation.
    private static String normalize(String text) {

        return text.toLowerCase(Locale.ROOT)
            .replaceAll("['’]s\\b", "")
            .replaceAll("[^a-z0-9]+", " ")
            .trim();
    }

    // Recognize synonyms and plural words.
    private static String canonical(String word) {

        return switch (word) {

            case "break", "breaks", "vacation",
                 "vacations", "recesses" -> "recess";

            case "classes", "class",
                 "courses", "course" -> "course";

            case "clubs" -> "club";
            case "teachers" -> "teacher";
            case "emails" -> "email";

            case "scores", "results", "result" -> "score";

            case "games", "matches", "match" -> "game";

            case "tryouts" -> "tryout";

            case "starts", "begin", "begins",
                 "beginning" -> "start";

            case "practices" -> "practice";
            case "coaches" -> "coach";
            case "teams" -> "team";
            case "sports" -> "sport";
            case "seasons" -> "season";
            case "dates" -> "date";
            case "boy" -> "boys";
            case "girl" -> "girls";

            default -> word;
        };
    }

    // Extract normalized keywords.
    private static Set<String> words(String text) {

        Set<String> result = new LinkedHashSet<>();

        for (String word : normalize(text).split(" ")) {
            if (!word.isBlank()) {
                result.add(canonical(word));
            }
        }

        return result;
    }

    // Check whether text contains an exact word.
    private static boolean contains(
            String text, String word) {

        return (" " + normalize(text) + " ")
            .contains(" " + word + " ");
    }

    // Load the knowledge database.
    private static List<Entry> load() throws Exception {

        List<Entry> entries = new ArrayList<>();

        try (var files = Files.list(Path.of("database"))) {

            for (Path file : files.sorted().toList()) {

                if (!Files.isRegularFile(file)
                        || !file.toString().endsWith(".txt")) {
                    continue;
                }

                String section = "";
                String filename = file.getFileName().toString();

                // Contacts are handled separately.
                if (filename.equals("contacts.txt")) continue;

                for (String raw : Files.readAllLines(file)) {

                    String line = raw.strip();

                    if (line.isBlank()
                            || line.startsWith("Source:")
                            || line.startsWith("Sources:")
                            || line.startsWith("https://")
                            || line.startsWith("http://")) {

                        continue;
                    }

                    String heading = line.replaceAll(
                        "\\s*\\([^)]*\\)$", ""
                    ).strip();

                    // Preserve database headings.
                    if (!line.contains("|")
                            && !line.contains(":")
                            && line.length() < 110
                            && heading.matches(".*[A-Z].*")
                            && heading.equals(
                                heading.toUpperCase(Locale.ROOT)
                            )) {

                        section = line;
                        continue;
                    }

                    entries.add(
                        new Entry(filename, section, line)
                    );
                }
            }
        }

        return entries;
    }

    // SCHOOL CALENDAR

    public static String calendarAnswer(String question)
            throws Exception {

        String q = normalize(question);
        Set<String> terms = words(q);

        if (!(terms.contains("when")
                || terms.contains("date"))) {
            return "";
        }

        if (q.matches(
            ".*\\b(compare|before|after|until|long|many|football|game|games|score)\\b.*"
        )) {
            return "";
        }

        String event = "";

        for (String name : List.of(
                "thanksgiving", "winter",
                "spring", "presidents")) {

            if (terms.contains(name)) {

                if (!event.isEmpty()) return "";

                event = name;
            }
        }

        if (event.isEmpty()
                || (!event.equals("thanksgiving")
                && !terms.contains("recess"))) {

            return "";
        }

        List<Entry> matches = new ArrayList<>();

        for (Entry e : load()) {

            if (e.file.equals("calendar.txt")
                    && e.text.contains("|")
                    && contains(e.text, event)
                    && words(e.text).contains("recess")) {

                matches.add(e);
            }
        }

        Matcher year = Pattern.compile(
            "\\b20\\d{2}\\b"
        ).matcher(q);

        if (year.find()) {

            String requested = year.group();

            matches.removeIf(e ->
                !e.section.contains(requested)
                && !e.text.contains(requested)
            );
        }

        if (matches.isEmpty()) return "";

        StringBuilder dates = new StringBuilder();

        for (Entry e : matches) {
            dates.append(e.section)
                .append(": ")
                .append(e.text)
                .append("\n");
        }

        return dates + "\nSource: calendar.txt";
    }

    // Convert a month name into a month number.
    private static int monthNumber(String value) {

        String prefix = value.substring(0, 3)
            .toUpperCase(Locale.ROOT);

        for (Month month : Month.values()) {
            if (month.name().startsWith(prefix)) {
                return month.getValue();
            }
        }

        throw new IllegalArgumentException(
            "Unknown month: " + value
        );
    }

    // Calculate the next break chronologically.
    public static String nextBreakAnswer(
            String question, LocalDate today)
            throws Exception {

        Set<String> terms = words(question);

        if (!terms.contains("recess")
                || !(terms.contains("next")
                || terms.contains("upcoming"))) {

            return "";
        }

        // Named holidays are handled separately.
        if (terms.stream().anyMatch(
            Set.of(
                "winter", "spring", "thanksgiving",
                "february", "april", "presidents"
            )::contains
        )) {
            return "";
        }

        Pattern dateRange = Pattern.compile(
            "^([A-Za-z]{3,9})\\s+(\\d{1,2})"
            + "(?:\\s*[-–—]\\s*"
            + "(?:([A-Za-z]{3,9})\\s+)?"
            + "(\\d{1,2}))?$"
        );

        List<BreakDate> breaks = new ArrayList<>();

        for (Entry entry : load()) {

            if (!entry.file.equals("calendar.txt")
                    || !entry.text.contains("|")) {
                continue;
            }

            String[] fields = entry.text.split("\\|", 2);

            if (!words(fields[1]).contains("recess")) {
                continue;
            }

            Matcher year = Pattern.compile(
                "^20\\d{2}\\b"
            ).matcher(entry.section);

            Matcher date = dateRange.matcher(
                fields[0].strip()
            );

            if (!year.find() || !date.matches()) {
                continue;
            }

            try {

                int y = Integer.parseInt(year.group());
                int m = monthNumber(date.group(1));

                LocalDate start = LocalDate.of(
                    y, m, Integer.parseInt(date.group(2))
                );

                int endMonth = date.group(3) == null
                    ? m
                    : monthNumber(date.group(3));

                int endYear = endMonth < m ? y + 1 : y;

                LocalDate end = date.group(4) == null
                    ? start
                    : LocalDate.of(
                        endYear,
                        endMonth,
                        Integer.parseInt(date.group(4))
                    );

                if (!end.isBefore(start)) {

                    breaks.add(
                        new BreakDate(
                            start,
                            end,
                            fields[1].split(";", 2)[0]
                                .strip()
                                .replaceAll("[.]$", "")
                        )
                    );
                }

            } catch (
                DateTimeException |
                IllegalArgumentException ignored
            ) {
                // Skip invalid date records.
            }
        }

        BreakDate next = breaks.stream()
            .filter(b -> !b.end.isBefore(today))
            .min(Comparator.comparing(BreakDate::start))
            .orElse(null);

        if (next == null) {
            return "No upcoming recess is recorded "
                + "in the available school calendar.";
        }

        DateTimeFormatter format =
            DateTimeFormatter.ofPattern(
                "MMMM d, uuuu", Locale.US
            );

        String dates = next.start.format(format);

        if (!next.start.equals(next.end)) {
            dates += " to " + next.end.format(format);
        }

        String intro = next.start.isAfter(today)
            ? "The next school break is "
            : "The current school break is ";

        return intro
            + next.name.toLowerCase(Locale.ROOT)
            + ", " + dates
            + ".\nSource: school calendar.";
    }

    // ATHLETICS

    public static String athleticsAnswer(String question)
            throws Exception {

        String q = normalize(question);
        Set<String> terms = words(q);

        if (!terms.contains("tryout")
                && !terms.contains("start")) {
            return "";
        }

        if (q.matches(
            ".*\\b(register|registration|sign up|requirements|eligible|eligibility|cost|fee|fees|cancelled|canceled)\\b.*"
        )) {
            return "";
        }

        Set<String> keywords = new LinkedHashSet<>(terms);

        keywords.removeAll(STOP);

        keywords.removeAll(Set.of(
            "tryout", "start", "season", "sport",
            "date", "team", "scheduled", "schedule",
            "time", "times", "held", "take", "place"
        ));

        String requestedYear = "";

        Matcher year = Pattern.compile(
            "\\b20\\d{2}\\b"
        ).matcher(q);

        if (year.find()) requestedYear = year.group();

        keywords.removeIf(w -> w.matches("20\\d{2}"));

        if (keywords.isEmpty()) return "";

        Set<String> results = new LinkedHashSet<>();

        for (Entry e : load()) {

            if (!e.file.equals("athletics.txt")) continue;

            if (!e.text.matches(
                "^\\d{4}-\\d{2}-\\d{2}\\s*\\|.*"
            )) {
                continue;
            }

            String[] fields = e.text.split("\\|", 2);
            String date = fields[0].strip();

            if (!requestedYear.isEmpty()
                    && !date.startsWith(requestedYear)) {

                continue;
            }

            for (String sport : fields[1].split(",")) {

                Set<String> sportWords = words(sport);

                if (sportWords.containsAll(keywords)) {

                    String sportName = sport.strip();

                    if (!sportName.isEmpty()) {

                        sportName =
                            Character.toUpperCase(
                                sportName.charAt(0)
                            )
                            + sportName.substring(1);

                        results.add(sportName + ": " + date);
                    }
                }
            }
        }

        if (results.isEmpty()) return "";

        return "Scheduled athletic start dates:\n\n"
            + String.join("\n", results)
            + "\n\nExact tryout dates and times "
            + "should be confirmed with the athletics department."
            + "\nSource: athletics.txt";
    }

    // COURSE AND TEACHER ASSIGNMENTS

    public static String courseTeacherAnswer(String question)
            throws Exception {

        String q = normalize(question);

        Matcher match = Pattern.compile(
            "^(?:who teaches|who is the teacher for|"
            + "who is the teacher of|who is teaching|"
            + "who is the teacher in) (.+)$"
        ).matcher(q);

        if (!match.matches()) {

            match = Pattern.compile(
                "^who is (?:the )?(.+) teacher$"
            ).matcher(q);

            if (!match.matches()) return "";
        }

        String course = match.group(1)
            .replaceFirst("^(?:the )", "")
            .replaceFirst(
                " (?:at bmhs|at school|this year)$", ""
            );

        Set<String> teachers = new LinkedHashSet<>();

        Path assignments = Path.of(
            "database", "course_assignments.txt"
        );

        if (Files.isRegularFile(assignments)) {

            for (String line : Files.readAllLines(assignments)) {

                if (line.strip().startsWith("#")) continue;

                String[] fields = line.split("\\|", -1);

                if (fields.length >= 2
                        && normalize(fields[0]).equals(course)
                        && !fields[1].isBlank()) {

                    teachers.add(fields[1].strip());
                }
            }
        }

        if (teachers.isEmpty()) {
            return "I don't have a verified teacher assignment "
                + "for that course. The staff directory does not "
                + "establish who teaches each individual class. "
                + "Please confirm with school counseling.";
        }

        return "The recorded teacher"
            + (teachers.size() > 1 ? "s are " : " is ")
            + String.join(", ", teachers)
            + ".\nSource: course assignments.";
    }

    // Retrieve explicitly named AP courses.
    public static String apCoursesAnswer(String question)
            throws Exception {

        Set<String> terms = words(question);

        if (!terms.contains("ap")
                || !terms.contains("course")) {

            return "";
        }

        Set<String> remaining = new HashSet<>(terms);

        remaining.removeAll(STOP);

        remaining.removeAll(Set.of(
            "ap", "course", "list", "there",
            "take", "get", "different", "which",
            "advanced", "placement", "brien", "mcmahon"
        ));

        if (!remaining.isEmpty()) return "";

        Set<String> courses = new TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );

        for (Entry e : load()) {

            if (!e.file.equals("classes.txt")) continue;

            Matcher m = Pattern.compile(
                "(?:^|[:,;])\\s*(AP\\s+[^,;:.]+)"
            ).matcher(e.text);

            while (m.find()) {

                String course = m.group(1).strip();

                if (!course.toLowerCase(Locale.ROOT)
                        .startsWith("ap and ")) {

                    courses.add(course);
                }
            }
        }

        if (courses.isEmpty()) {
            return "The database does not contain "
                + "a list of named AP courses.";
        }

        return "The available catalog records mention "
            + "these AP course examples:\n\n- "
            + String.join("\n- ", courses)
            + "\n\nThis is not a complete or verified "
            + "current BMHS offering list. "
            + "Some examples are district-wide; "
            + "confirm availability with counseling.";
    }

    // Format teacher information naturally.
    public static String teacherAnswer(
            String knowledge, boolean emailOnly) {

        Set<String> answers = new LinkedHashSet<>();

        Pattern emailPattern = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
        );

        for (String line : knowledge.lines().toList()) {

            if (!line.startsWith("[teachers.txt")) continue;

            int end = line.indexOf(']');

            if (end < 0) continue;

            String section = line.substring(0, end)
                .replaceFirst(
                    "^\\[teachers\\.txt\\s*/?\\s*", ""
                );

            String[] fields = line.substring(end + 1)
                .strip()
                .split("\\|", -1);

            String name = fields[0].strip();

            if (name.isEmpty()) continue;

            Matcher email = emailPattern.matcher(
                line.substring(end + 1)
            );

            String address = email.find() ? email.group() : "";

            String contact = address.isEmpty()
                ? "No email is recorded."
                : "Email: " + address;

            StringBuilder answer = new StringBuilder(name);

            if (!emailOnly) {

                if (!section.isEmpty()) {
                    answer.append(" is listed in the ")
                        .append(section.toLowerCase(Locale.ROOT))
                        .append(
                            " section of the BMHS staff directory."
                        );
                } else {
                    answer.append(
                        " is listed in the BMHS staff directory."
                    );
                }

                for (int i = 1; i < fields.length; i++) {

                    String role = fields[i].strip();

                    if (!role.isEmpty()
                            && !emailPattern.matcher(role).find()) {

                        answer.append(" Recorded information: ")
                            .append(role)
                            .append(".");
                    }
                }

                answer.append("\n").append(contact);

            } else {

                answer.append(": ").append(contact);
            }

            answers.add(answer.toString());
        }

        return String.join("\n\n", answers);
    }

    // CONTACT REFERRAL SYSTEM

    private static String contactNormalize(String text) {

        return normalize(text)
            .replaceAll("\\bboy s\\b", "boys")
            .replaceAll("\\bgirl s\\b", "girls")
            .replaceAll(
                "\\b(?:boy|male|mens|men)\\b", "boys"
            )
            .replaceAll(
                "\\b(?:girl|female|womens|women)\\b", "girls"
            );
    }

    // Score contacts according to matching aliases.
    private static int contactScore(
            String q, String aliases) {

        int score = 0;

        for (String alias : aliases.split(";")) {

            String a = contactNormalize(alias);

            if (!a.isBlank()
                    && (" " + q + " ").contains(" " + a + " ")) {

                score = Math.max(
                    score, a.split(" ").length
                );
            }
        }

        return score;
    }

    // Load verified contacts from the contact database.
    private static List<Contact> loadContacts()
            throws Exception {

        List<Contact> result = new ArrayList<>();

        Path file = Path.of("database", "contacts.txt");

        if (Files.isRegularFile(file)) {

            for (String line : Files.readAllLines(file)) {

                if (line.isBlank()
                        || line.strip().startsWith("#")) {

                    continue;
                }

                String[] f = line.split("\\|", -1);

                if (f.length == 5
                        && Arrays.stream(f)
                            .noneMatch(String::isBlank)) {

                    result.add(
                        new Contact(
                            f[0].strip(),
                            f[1].strip(),
                            f[2].strip(),
                            f[3].strip(),
                            f[4].strip()
                        )
                    );
                }
            }
        }

        // Retrieve club advisors from clubs.txt.
        Path clubs = Path.of("database", "clubs.txt");

        if (Files.isRegularFile(clubs)) {

            Pattern email = Pattern.compile(
                "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
            );

            for (String line : Files.readAllLines(clubs)) {

                String[] f = line.split("\\|", -1);

                if (f.length < 4) continue;

                Matcher m = email.matcher(f[3]);

                List<String> addresses = new ArrayList<>();

                while (m.find()) addresses.add(m.group());

                if (addresses.isEmpty()) continue;

                String club = f[0].strip();

                String aliases = club + ";"
                    + club.replaceFirst("(?i)^BMHS\\s+", "")
                        .replaceFirst("\\s*\\(.*\\)$", "");

                if (club.contains("Coding Boot Club")) {

                    aliases += ";coding club;coding boot club";
                }

                result.add(
                    new Contact(
                        "club",
                        aliases,
                        f[2].strip(),
                        club + " advisor",
                        String.join("; ", addresses)
                    )
                );
            }
        }

        return result;
    }

    // Determine the most appropriate school contact.
    public static String contactReferral(String question)
            throws Exception {

        String q = contactNormalize(question);

        List<Contact> contacts = loadContacts();
        List<Contact> selected = new ArrayList<>();

        boolean boys = contains(q, "boys");
        boolean girls = contains(q, "girls");

        // Specific club advisors take priority.
        int bestClub = contacts.stream()
            .filter(c -> c.category.equals("club"))
            .mapToInt(c -> contactScore(q, c.aliases))
            .max()
            .orElse(0);

        if (bestClub > 0
                && (contains(q, "club")
                || contains(q, "advisor")
                || contains(q, "meeting")
                || contains(q, "meet"))) {

            for (Contact c : contacts) {

                if (c.category.equals("club")
                        && contactScore(q, c.aliases)
                            == bestClub) {

                    selected.add(c);
                }
            }
        }

        // Select the appropriate coach.
        if (selected.isEmpty()) {

            List<Contact> coaches = new ArrayList<>();

            for (Contact c : contacts) {

                if (!c.category.equals("coach")
                        || contactScore(q, c.aliases) == 0) {

                    continue;
                }

                String role = contactNormalize(c.role);

                // Distinguish boys' and girls' teams.
                if (boys && !girls
                        && contains(role, "girls")) {
                    continue;
                }

                if (girls && !boys
                        && contains(role, "boys")) {
                    continue;
                }

                // Distinguish indoor and outdoor sports.
                if (contains(q, "indoor")
                        && contains(role, "outdoor")) {
                    continue;
                }

                if (contains(q, "outdoor")
                        && contains(role, "indoor")) {
                    continue;
                }

                // Distinguish field hockey and ice hockey.
                if (contains(q, "field")
                        && contains(role, "hockey")
                        && !contains(role, "field")) {
                    continue;
                }

                if (contains(q, "ice")
                        && contains(role, "field")) {
                    continue;
                }

                coaches.add(c);
            }

            int best = coaches.stream()
                .mapToInt(c -> contactScore(q, c.aliases))
                .max()
                .orElse(0);

            if (best > 0) {

                for (Contact c : coaches) {

                    if (contactScore(q, c.aliases) == best) {
                        selected.add(c);
                    }
                }

                // Include the athletic director as a backup.
                contacts.stream()
                    .filter(c -> c.category.equals("athletics"))
                    .findFirst()
                    .ifPresent(selected::add);

            } else {

                // Select the appropriate department.
                for (String category : List.of(
                    "athletics",
                    "attendance",
                    "ib",
                    "science",
                    "english",
                    "social",
                    "arts",
                    "counseling"
                )) {

                    for (Contact c : contacts) {

                        if (c.category.equals(category)
                                && contactScore(q, c.aliases) > 0) {

                            selected.add(c);
                        }
                    }

                    if (!selected.isEmpty()) break;
                }
            }
        }

        // Default to the school main office.
        if (selected.isEmpty()) {

            contacts.stream()
                .filter(c -> c.category.equals("main"))
                .findFirst()
                .ifPresent(selected::add);
        }

        if (selected.isEmpty()) {

            return "Please consult the official BMHS "
                + "contact directory: "
                + "https://bmhs.norwalkps.org/";
        }

        return "For confirmation, contact:\n"
            + selected.stream()
                .map(Contact::display)
                .distinct()
                .reduce((a, b) -> a + "\n\n" + b)
                .orElse("")
            + "\n\nThese are published school contacts; "
            + "confirm current assignments with BMHS.";
    }

    // Recognize explicit requests for school contacts.
    public static boolean asksForReferral(String question) {

        String q = contactNormalize(question);

        return q.matches(
            ".*\\b(who should i contact|who can i contact|"
            + "who do i contact|who should i email|"
            + "who can i email|who do i email|who coaches)\\b.*"
        )

        || (
            q.matches(
                ".*\\b(coach|coaches|advisor|athletic director)\\b.*"
            )

            && q.matches(
                ".*\\b(who|email|contact|phone)\\b.*"
            )
        );
    }

    // GENERAL DATABASE SEARCH

    public static String search(String question)
            throws Exception {

        List<Entry> entries = load();

        String q = normalize(question);

        // Search for specific teachers.
        Matcher person = TITLE.matcher(q);

        if (person.find()) {

            String name = person.group(1);

            List<Entry> matches = nameMatches(entries, name);

            if (matches.isEmpty()
                    && name.endsWith("s")
                    && name.length() > 3) {

                matches = nameMatches(
                    entries,
                    name.substring(0, name.length() - 1)
                );
            }

            // Correct misspelled surnames.
            if (matches.isEmpty()) {

                String corrected = correctName(entries, name);

                if (!corrected.isEmpty()) {

                    System.out.println(
                        "Searching instead for: " + corrected
                    );

                    matches = nameMatches(entries, corrected);
                }
            }

            return format(matches, 12);
        }

        Set<String> keywords = words(q);

        keywords.removeAll(STOP);
        keywords.removeIf(w -> w.length() < 2);

        if (keywords.isEmpty()) return "";

        // Detect the question category.
        boolean sports = q.matches(
            ".*\\b(football|soccer|basketball|lacrosse|"
            + "baseball|softball|volleyball|hockey|swimming|"
            + "wrestling|track|tennis|golf|cheerleading|"
            + "fencing|score|scores|game|games)\\b.*"
        );

        boolean athleticsQuestion = q.matches(
            ".*\\b(tryout|tryouts|practice|practices|"
            + "registration|register|start|starts|begin|begins|"
            + "coach|coaches|athletics|eligibility)\\b.*"
        );

        boolean calendar = !sports && (
            keywords.contains("recess")
            || keywords.contains("thanksgiving")
            || q.matches(
                ".*\\b(calendar|dismissal|holiday|"
                + "midterm|midterms|finals|psat|sat|no school)\\b.*"
            )
        );

        // Prioritize the relevant database file.
        String preferred = "";

        if (calendar) {
            preferred = "calendar.txt";
        } else if (athleticsQuestion && sports) {
            preferred = "athletics.txt";
        } else if (sports) {
            preferred = "scores.txt";
        } else if (keywords.contains("athletics")) {
            preferred = "athletics.txt";
        } else if (keywords.contains("club")) {
            preferred = "clubs.txt";
        } else if (keywords.contains("course")) {
            preferred = "classes.txt";
        } else if (keywords.contains("teacher")
                || keywords.contains("email")) {
            preferred = "teachers.txt";
        } else if (q.matches(
            ".*\\b(policy|policies|attendance|graduation|"
            + "credits|absence|absences)\\b.*"
        )) {
            preferred = "policies.txt";
        }

        // Calculate keyword frequencies.
        Map<String, Integer> frequency = new HashMap<>();

        List<Set<String>> vocabulary = new ArrayList<>();

        for (Entry e : entries) {

            Set<String> terms = words(e.text + " " + e.section);

            vocabulary.add(terms);

            for (String word : keywords) {

                if (terms.contains(word)) {
                    frequency.merge(word, 1, Integer::sum);
                }
            }
        }

        // Rank individual records.
        List<Match> ranked = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {

            Entry e = entries.get(i);

            double score = 0;

            Set<String> body = words(e.text);

            for (String word : keywords) {

                if (vocabulary.get(i).contains(word)) {

                    double weight = 1 + Math.log(
                        (entries.size() + 1.0)
                        / (frequency.get(word) + 1.0)
                    );

                    score += body.contains(word)
                        ? weight
                        : weight * 0.25;
                }
            }

            if (score > 0) {

                if (e.file.equals(preferred)) {
                    score *= 3.0;
                }

                // Reduce irrelevant historical scores.
                if (athleticsQuestion
                        && sports
                        && e.file.equals("scores.txt")) {

                    score *= 0.15;
                }

                // Prioritize dated athletic records.
                if (athleticsQuestion
                        && e.file.equals("athletics.txt")
                        && e.text.matches(
                            "^\\d{4}-\\d{2}-\\d{2}.*"
                        )) {

                    score *= 2.0;
                }

                // Improve historical score retrieval.
                if (sports
                        && !athleticsQuestion
                        && e.file.equals("scores.txt")
                        && e.text.matches(
                            "^\\d{4}-\\d{2}-\\d{2}.*"
                        )) {

                    String[] fields = e.text.split("\\|", -1);

                    if (fields.length >= 6) {

                        Set<String> sportWords = words(fields[1]);

                        Set<String> opponentWords = words(fields[2]);

                        boolean sportMatch = keywords.stream()
                            .anyMatch(sportWords::contains);

                        boolean opponentMatch = keywords.stream()
                            .anyMatch(opponentWords::contains);

                        if (sportMatch) score *= 1.5;

                        if (sportMatch && opponentMatch) {
                            score *= 2.0;
                        }
                    }
                }

                ranked.add(new Match(e, score));
            }
        }

        ranked.sort(
            Comparator.comparingDouble(Match::score)
                .reversed()
        );

        return format(
            ranked.stream().map(Match::entry).toList(),
            10
        );
    }

    // Additional context for the language model, not a hardcoded answer.
    public static String searchForModel(String question) throws Exception {
        String q = normalize(question);
        boolean grade = q.matches(".*\\b(freshman|freshmen|sophomore|sophomores|junior|juniors|senior|seniors|(?:9th|10th|11th|12th|ninth|tenth|eleventh|twelfth) grade|grade (?:9|10|11|12))\\b.*");
        boolean courses = words(q).contains("course") || q.matches(".*\\b(schedule|elective|electives|subjects|take|taking|graduation)\\b.*");
        String ranked = search(question);
        if (!grade || !courses) return ranked;

        // A grade-level question often matches few exact keywords. Include
        // the catalog context, including its availability and eligibility caveats.
        StringBuilder extra = new StringBuilder();
        for (String file : List.of("classes.txt", "policies.txt")) {
            Path path = Path.of("database", file);
            if (!Files.isRegularFile(path)) continue;
            extra.append("\n[" + file + " — grade planning context]\n");
            for (String raw : Files.readAllLines(path)) {
                String line = raw.strip();
                if (line.isBlank() || line.startsWith("Source:") || line.startsWith("Sources:")) continue;
                if (line.equals("SOURCES AND CATALOG INDEX")) break;
                if (extra.length() + line.length() + 1 > 8000) break;
                extra.append(line).append('\n');
            }
        }
        return extra + "\n[Ranked search results]\n" + ranked;
    }

    // Limit retrieved records and remove duplicates.
    private static String format(
            List<Entry> entries, int limit) {

        StringBuilder out = new StringBuilder();

        for (Entry e : entries.stream()
                .distinct()
                .limit(limit)
                .toList()) {

            if (out.length() + e.display().length() > 3000
                    && out.length() > 0) {

                break;
            }

            out.append(e.display()).append('\n');
        }

        return out.toString();
    }

    // Retrieve exact teacher name matches.
    private static List<Entry> nameMatches(
            List<Entry> entries, String name) {

        return entries.stream()
            .filter(e ->
                (
                    e.file.equals("teachers.txt")
                    || e.file.equals("clubs.txt")
                    || e.file.equals("general.txt")
                    || e.file.equals("athletics.txt")
                )
                && contains(e.text, name)
            )
            .toList();
    }

    // Correct misspelled teacher surnames.
    private static String correctName(
            List<Entry> entries, String name) {

        int best = name.length() >= 7 ? 2 : 1;

        Set<String> candidates = new HashSet<>();

        for (Entry e : entries) {

            if (!e.file.equals("teachers.txt")) continue;

            String field = e.text.split("\\|", 2)[0].strip();

            if (!field.matches("[\\p{L} .’'\\-]+")
                    || !field.contains(" ")) {

                continue;
            }

            String[] parts = normalize(field).split(" ");

            String surname = parts[parts.length - 1];

            if (surname.length() < 4) continue;

            int distance = editDistance(name, surname);

            if (distance < best) {
                best = distance;
                candidates.clear();
            }

            if (distance == best) {
                candidates.add(surname);
            }
        }

        return candidates.size() == 1
            ? candidates.iterator().next()
            : "";
    }

    // Levenshtein distance algorithm.
    private static int editDistance(String a, String b) {

        int[][] d = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            d[i][0] = i;
        }

        for (int j = 0; j <= b.length(); j++) {
            d[0][j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {

            for (int j = 1; j <= b.length(); j++) {

                d[i][j] = Math.min(
                    Math.min(
                        d[i - 1][j] + 1,
                        d[i][j - 1] + 1
                    ),
                    d[i - 1][j - 1]
                    + (a.charAt(i - 1)
                        == b.charAt(j - 1) ? 0 : 1)
                );
            }
        }

        return d[a.length()][b.length()];
    }
}