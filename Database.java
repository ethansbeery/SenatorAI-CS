import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Small file-based knowledge store; no model calls or hardcoded course answers. */
public class Database {
    private static final Path ROOT = Path.of("database");
    private static final Set<String> FILES = Set.of("general.txt", "courses.txt", "pathways.txt",
        "curriculum.txt", "assignments.txt", "policies.txt", "resources.txt", "calendar.txt", "scores.txt", "syllabus.txt", "exams.txt");
    private static final Set<String> STOP = Set.of("a","an","the","to","of","for","at","in","on","and",
        "or","is","are","do","does","can","i","my","me","you","what","which","how","when","where",
        "should","would","could","please","about","tell","be","it","this","that","with","from","take","want");
    private record Entry(String file, String heading, String text) {
        String display() { return "[" + file + " / " + heading + "] " + text; }
    }
    private record Match(Entry entry, double score) {}

    public static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("['’]s\\b", "")
            .replaceAll("[^a-z0-9]+", " ").strip();
    }
    private static Set<String> words(String text) {
        Set<String> terms = new LinkedHashSet<>();
        String s = normalize(text)
            .replaceAll("\\b(?:freshman|freshmen|ninth)\\b", "grade 9")
            .replaceAll("\\b(?:sophomore|sophomores|tenth)\\b", "grade 10")
            .replaceAll("\\b(?:junior|juniors|eleventh)\\b", "grade 11")
            .replaceAll("\\b(?:senior|seniors|twelfth)\\b", "grade 12")
            .replaceAll("\\b(?:ap csa|ap cs a)\\b", "ap computer science a")
            .replaceAll("\\b(?:computer science 1|cs1)\\b", "cs 1")
            .replaceAll("\\b(?:artificial intelligence|introduction to ai)\\b", "intro ai")
            .replaceAll("\\b(?:higher level)\\b", "hl")
            .replaceAll("\\b(?:standard level)\\b", "sl");
        for (String w : s.split(" ")) {
            String canonical = switch (w) {
                case "class", "classes", "courses" -> "course";
                case "pathways", "sequence", "sequences", "path" -> "pathway";
                case "projects", "assignments", "homework" -> "assignment";
                case "grades", "grading", "gradebook" -> "grade";
                case "quizzes", "tests", "assessment", "assessments" -> "quiz";
                case "exams", "examination", "examinations" -> "exam";
                case "scores", "results", "result", "points", "standings", "leaderboard" -> "score";
                case "competition", "competitions", "tournament", "tournaments", "codequest" -> "competition";
                case "teams" -> "team";
                case "won", "winner", "winning", "wins" -> "win";
                case "syllabi", "units", "curriculum", "outline" -> "syllabus";
                case "deadlines", "due" -> "deadline";
                case "policies", "rules" -> "policy";
                default -> w;
            };
            if (!canonical.isBlank() && !STOP.contains(canonical)) terms.add(canonical);
        }
        return terms;
    }
    private static List<Entry> load() throws Exception {
        List<Entry> entries = new ArrayList<>();
        for (String name : new TreeSet<>(FILES)) {
            Path path = ROOT.resolve(name);
            if (!Files.isRegularFile(path)) continue;
            List<String> lines = Files.readAllLines(path);
            String heading = lines.isEmpty() ? name : lines.get(0).strip();
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).strip();
                if (!line.isBlank() && !line.startsWith("#")) entries.add(new Entry(name, heading, line));
            }
        }
        return entries;
    }
    private static boolean coursePlanning(String q) {
        return Pattern.compile("\\b(pathway|pathways|course|courses|class|classes|freshman|sophomore|junior|senior|ninth|tenth|eleventh|twelfth|prerequisite|prerequisites|grade (?:9|10|11|12)|cs 1|cs1|intro to ai|ap computer science|ap csa|ap cs a|ib cs|ib computer science)\\b").matcher(q).find();
    }
    public static String search(String question) throws Exception {
        String q = normalize(question);
        Set<String> keywords = words(question);
        List<Entry> entries = load();
        boolean competition = q.matches(".*\\b(codequest|code quest|competition|competitions|tournament|team|teams|leaderboard|standings|won|winner|win|scores|results)\\b.*");
        boolean externalExam = q.matches(".*\\b(ap|ib|csa|hl|sl|paper|ia|internal assessment|bluebook)\\b.*") && q.matches(".*\\b(exam|exams|test|tests|paper|papers|ia|assessment|assessments|weight|weighting|score|scores|format)\\b.*");
        boolean syllabus = keywords.contains("syllabus") || q.matches(".*\\b(learn|learning|cover|covered|topics|teach|taught|semester|syllabus|syllabi|curriculum|what do (?:you|we|students) do)\\b.*");
        boolean planning = coursePlanning(q) && !competition && !externalExam && !syllabus;
        Set<String> preferred = new HashSet<>();
        if (planning) { preferred.add("courses.txt"); preferred.add("pathways.txt"); }
        if (syllabus && !competition) { preferred.add("syllabus.txt"); preferred.add("courses.txt"); }
        if (competition && !externalExam) preferred.add("scores.txt");
        if (externalExam) preferred.add("exams.txt");
        if (keywords.contains("assignment")) preferred.add("assignments.txt");
        if (keywords.contains("policy") || q.matches(".*\\b(late|grading|gradebook|percent|integrity)\\b.*")) preferred.add("policies.txt");
        if (!externalExam && (keywords.contains("deadline") || keywords.contains("quiz") || q.matches(".*\\b(calendar|upcoming|date)\\b.*"))) preferred.add("calendar.txt");
        if (q.matches(".*\\b(resource|resources|study|tutorial|documentation)\\b.*")) preferred.add("resources.txt");
        if (q.matches(".*\\b(medina|teacher|email|contact)\\b.*")) preferred.add("general.txt");
        // Inverse-frequency weighting rewards uncommon query terms.
        Map<String,Integer> frequency = new HashMap<>();
        for (Entry e : entries) for (String term : words(e.text))
            if (keywords.contains(term)) frequency.merge(term, 1, Integer::sum);
        List<Match> ranked = new ArrayList<>();
        for (Entry e : entries) {
            Set<String> body = words(e.text);
            double score = 0;
            for (String term : keywords) if (body.contains(term))
                score += 1 + Math.log((entries.size()+1.0)/(frequency.get(term)+1.0));
            if (preferred.contains(e.file)) score = score * 2.5 + 1.0;
            if (competition && e.file.equals("scores.txt") && !externalExam
                && q.matches(".*\\b(last year|last school year|2025 2026)\\b.*")
                && e.text.contains("2025–2026")) score += 8;
            if (e.file.equals("syllabus.txt") && syllabus) score += 2;
            if (e.file.equals("exams.txt") && externalExam) score += 3;
            // Keep unrelated fictional entries out of general educational answers.
            if (e.text.startsWith("DEMO ONLY") && !preferred.contains(e.file)) continue;
            if (score > 0) ranked.add(new Match(e, score));
        }
        ranked.sort(Comparator.comparingDouble(Match::score).reversed());
        LinkedHashSet<Entry> selected = new LinkedHashSet<>();
        // Preserve all seven sequences for course planning, avoiding truncated pathways.
        if (competition && !externalExam) entries.stream().filter(e -> e.file.equals("scores.txt") && e.text.startsWith("REPORTED RESULT")).forEach(selected::add);
        if (planning) entries.stream().filter(e -> e.file.equals("pathways.txt")).forEach(selected::add);
        int maximum = planning ? 20 : (syllabus || externalExam || competition ? 14 : 10);
        for (Match m : ranked) {
            if (selected.size() >= maximum) break;
            selected.add(m.entry);
        }
        StringBuilder out = new StringBuilder();
        for (Entry e : selected) {
            String line = e.display();
            if (out.length()+line.length()+1 > 7600) break;
            out.append(line).append('\n');
        }
        return out.toString();
    }
    public static String searchForModel(String question) throws Exception { return search(question); }
    public static String contact() throws Exception {
        for (Entry e : load()) if (e.file.equals("general.txt") && e.text.startsWith("Teacher:")) return e.text;
        return "Ask Ms. Medina through your official class channel.";
    }
}
