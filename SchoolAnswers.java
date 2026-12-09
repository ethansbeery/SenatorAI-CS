
/** Direct answers are limited to simple, reliable class information. */
public class SchoolAnswers {

    public static String normalize(String text) {
        return Database.normalize(text);
    }

    public static String direct(String question) throws Exception {

        String q = normalize(question);

        if (q.matches(
            "^(who is (?:ms |mrs )?medina|"
            + "who is (?:my|the) (?:computer science )?teacher|"
            + "what is (?:ms |mrs )?medina email|"
            + "(?:ms |mrs )?medina email|"
            + "how (?:can|do) i contact (?:ms |mrs )?medina)$"
        )) {
            return Database.contact();
        }

        return "";
    }

    public static String referral() {
        return "For confirmed class requirements, ask Ms. Medina "
            + "or check her official class materials.";
    }
}
