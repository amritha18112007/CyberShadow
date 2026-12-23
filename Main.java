import java.io.FileInputStream;
import java.io.IOException;
import java.util.logging.LogManager;
import java.util.logging.Logger;

import db.PlayerDAO;
import game.Game;
import model.Player;
import utils.PwdUtil;
import utils.SecurityQuestions;
import utils.Ui;

public class Main {

    public static final Logger logger = Logger.getLogger(Main.class.getName());
    static final int max_login_attempt = 3;
    static final PlayerDAO playerDAO = new PlayerDAO();

    public static void main(String[] args) {
        setupLogging();
        logger.info("CYBER SHADOW started.");
        Ui.clear();
        Ui.banner();
        boolean running = true;
        while (running) {
            Ui.menu("Register", "Login", "Forgot Password", "Exit");
            String choice = Ui.ask("guest", "~");
            switch (choice) {
                case "1":
                    register();
                    break;
                case "2": {
                    Player player = login();
                    if (player != null) {
                        new Game(player).start();
                        Ui.clear();
                        Ui.banner();
                    }
                    break;
                }
                case "3":
                    forgotPassword();
                    break;
                case "4":
                    logger.info("CYBER SHADOW exited.");
                    Ui.typeLine("Stay alert. Stay secure. Bye, agent.");
                    running = false;
                    break;
                default:
                    Ui.error("Please enter 1, 2, 3, or 4.");
            }
        }
    }

    static void setupLogging() {
        try (FileInputStream fis = new FileInputStream("logging.properties")) {
            LogManager.getLogManager().readConfiguration(fis);
        } catch (IOException e) {
            System.err.println("Could not setup logging: " + e.getMessage());
        }
    }

    static void register() {
        Ui.title("Registration");
        String username = Ui.input("Enter username: ");
        if (!username.matches("[A-Za-z0-9_.*@]{3,20}")) {
            Ui.error("Username must be 3 to 20 characters: letters, digits, @ or underscore .");
            return;
        }
        if (playerDAO.usernameExists(username)) {
            Ui.error("That username is already taken.");
            return;
        }
        String password = Ui.askPassword("Enter password: ");
        if (!isValidPassword(password)) {
            Ui.error("Password must be at least 8 characters and include an uppercase letter, a lowercase letter, a digit, and a special character.");
            return;
        }
        String confirm = Ui.askPassword("Confirm password: ");
        if (!password.equals(confirm)) {
            Ui.error("Passwords do not match.");
            return;
        }

        System.out.println();
        Ui.info("Select a security question for account recovery:");
        SecurityQuestions.printMenu();
        int questionId = readSecurityQuestionId();
        String rawAnswer = "";
        while (rawAnswer.isBlank()) {
            rawAnswer = Ui.input("Security answer: ").trim();
            if (rawAnswer.isBlank()) {
                Ui.error("Security answer cannot be empty.");
            }
        }

        String salt = PwdUtil.generateSalt();
        String hash = PwdUtil.hash(password, salt);
        String answerHash = PwdUtil.hash(rawAnswer.toLowerCase(), salt);

        if (playerDAO.register(username, hash, salt, questionId, answerHash)) {
            Player player = playerDAO.loadPlayer(username);
            if (player != null) {
                logger.info("New agent registered: " + username);
                Ui.loading("Creating secure agent profile");
                Ui.success("Registration successful! Welcome, Agent " + player.getUsername() + "!");
                Ui.sleep(600);
                new Game(player).start();
                Ui.clear();
                Ui.banner();
            } else {
                Ui.success("Registration successful! You can now log in.");
            }
        } else {
            logger.severe("Registration failed for username: " + username);
            Ui.error("Registration failed. Please try again.");
        }
    }

    static Player login() {
        Ui.title("Login");

        for (int attempt = 1; attempt <= max_login_attempt; attempt++) {
            String username = Ui.input("Username: ");
            String password = Ui.askPassword("Password: ");
            String[] credentials = playerDAO.getCredentials(username);
            boolean ok = credentials != null && PwdUtil.verify(password, credentials[1], credentials[0]);

            if (ok) {
                Player player = playerDAO.loadPlayer(username);
                if (player == null) {
                    Ui.error("Could not load your saved progress.");
                    return null;
                }
                logger.info("Agent logged in: " + player.getUsername());
                Ui.loading("Connecting to secure server");
                Ui.success("Login successful!");
                if (player.isAdmin()) {
                    Ui.typeLine("Admin session verified: ");
                } else {
                    Ui.typeLine("Welcome, Agent " + player.getUsername() + "!");
                }
                Ui.sleep(600);
                return player;
            }

            logger.warning("Failed login attempt #" + attempt + " for username: " + username);
            Ui.error("Invalid username or password. Attempts left: " + (max_login_attempt - attempt));
        }

        Ui.error("Too many failed attempts. Returning to the menu.");
        return null;
    }

    static void forgotPassword() {
        Ui.title("Account Recovery");
        String username = Ui.input("Enter username: ").trim();
        if (username.isEmpty()) {
            Ui.error("Username cannot be empty.");
            return;
        }
        String[] info = playerDAO.getSecurityRecoveryInfo(username);
        if (info == null) {
            Ui.error("Account not found.");
            return;
        }
        int playerId = Integer.parseInt(info[0]);
        String salt = info[1];
        String qIdStr = info[2];
        String storedAnswerHash = info[3];

        if (qIdStr == null || storedAnswerHash == null || salt == null) {
            Ui.warn("No security question is configured for this account. Log in and set one up from your profile prompt.");
            return;
        }

        int qId = Integer.parseInt(qIdStr);
        String questionText = SecurityQuestions.getText(qId);
        if (questionText == null) {
            Ui.warn("Saved security question is invalid.");
            return;
        }

        Ui.info("Security Question: " + questionText);
        String answerAttempt = Ui.input("Your answer: ").trim().toLowerCase();
        if (!PwdUtil.verify(answerAttempt, salt, storedAnswerHash)) {
            logger.warning("Failed security question recovery attempt for: " + username);
            Ui.error("Security answer does not match.");
            return;
        }

        String newPassword = Ui.askPassword("Enter new password: ");
        if (!isValidPassword(newPassword)) {
            Ui.error("Password must be at least 8 characters and include an uppercase letter, a lowercase letter, a digit, and a special character.");
            return;
        }
        String confirm = Ui.askPassword("Confirm new password: ");
        if (!newPassword.equals(confirm)) {
            Ui.error("Passwords do not match.");
            return;
        }
        String newHash = PwdUtil.hash(newPassword, salt);
        if (playerDAO.updatePasswordOnly(playerId, newHash)) {
            logger.info("Password recovered via security question for: " + username);
            Ui.success("Password updated! You can now log in.");
        } else {
            Ui.error("Could not update password. Please try again.");
        }
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= 8
                && password.matches("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#.$%^&+=!])(?=\\S+$).+$");
    }

    public static int readSecurityQuestionId() {
        while (true) {
            String pick = Ui.input("Pick a question [1-" + SecurityQuestions.questions.length + "]: ").trim();
            try {
                int id = Integer.parseInt(pick);
                if (id >= 1 && id <= SecurityQuestions.questions.length) {
                    return id;
                }
            } catch (NumberFormatException e) {
            }
            Ui.error("Please enter a number between 1 and " + SecurityQuestions.questions.length + ".");
        }
    }
}