
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Welcome to SenatorAI!");
        System.out.println("Ask me anything about BMHS.");
        System.out.println("Type 'exit' to quit.");

        while (true) {
            System.out.print("\nYou: ");
            String question = scanner.nextLine();

            if (question.equalsIgnoreCase("exit")) {
                break;
            }

            System.out.println("Thinking...");

            String response = AI.ask(question);

            System.out.println("AI: " + response);
        }

        scanner.close();
    }
}