package utils;

public class SecurityQuestions {
    public static final String[] questions = {
        "What was the name of your first school?",
        "What was the name of your first pet?",
        "What city were you born in?",
        "What is your favorite movie?",
        "What is your childhood nickname?"
    };

    public static void printMenu() {
        for (int i = 0; i < questions.length; i++) {
            System.out.println("  [" + (i + 1) + "] " + questions[i]);
        }
    }

    public static String getText(int id) {
        if (id < 1 || id > questions.length) {
            return null;
        }
        return questions[id - 1];
    }
}