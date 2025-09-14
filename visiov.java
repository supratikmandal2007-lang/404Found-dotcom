import java.util.*;
import java.util.stream.*;

public class VisionApp {

    private final Scanner scanner = new Scanner(System.in);
    private final VisionModule vision = new VisionModule();
    private final NLPModule nlp = new NLPModule();
    private final Dashboard dashboard = new Dashboard();

    public static void main(String[] args) {
        VisionApp app = new VisionApp();
        app.run();
    }

    private void run() {
        System.out.println("Welcome to VisionApp!");
        while (true) {
            System.out.println("Choose an option:");
            System.out.println("1. Object Recognition");
            System.out.println("2. Formula Recognition");
            System.out.println("3. Gesture Recognition");
            System.out.println("4. Translation");
            System.out.println("5. Show Dashboard Summary");
            System.out.println("6. Exit");
            System.out.print("Your choice: ");
            String choice = scanner.nextLine().trim();
            System.out.println();

            switch (choice) {
                case "1":
                    handleObjectRecognition();
                    break;
                case "2":
                    handleFormulaRecognition();
                    break;
                case "3":
                    handleGestureRecognition();
                    break;
                case "4":
                    handleTranslation();
                    break;
                case "5":
                    dashboard.printSummary();
                    System.out.println();
                    break;
                case "6":
                    System.out.println("Exiting. Goodbye!");
                    return;
                default:
                    System.out.println("Invalid choice. Try again.\n");
            }
        }
    }

    private void handleObjectRecognition() {
        System.out.print("Input (object keyword): ");
        String input = scanner.nextLine().trim().toLowerCase();
        dashboard.incrementTotalScans();
        VisionModule.Result res = vision.recognizeObject(input);
        if (res.found) {
            System.out.println("Detected Object: " + res.label);
            String explanation = nlp.explainObject(res.label);
            System.out.println("Explanation: " + explanation);
            dashboard.setLastUsedConcept(res.label);
            dashboard.incrementFeature("Object Recognition");
        } else {
            System.out.println("Could not confidently recognize the object. Closest guesses: " + String.join(", ", res.guesses));
            System.out.println("Tip: try a simpler keyword, e.g. 'plant', 'cat', 'bottle'.");
        }
        System.out.println();
    }

    private void handleFormulaRecognition() {
        System.out.print("Input (formula, e.g. F=ma): ");
        String input = scanner.nextLine().trim().toLowerCase();
        dashboard.incrementTotalScans();
        VisionModule.FormulaResult fres = vision.recognizeFormula(input);
        if (fres.found) {
            System.out.println("Detected Formula: " + fres.name);
            System.out.println("Explanation: " + fres.explanation);
            dashboard.setLastUsedConcept(fres.name);
            dashboard.incrementFeature("Formula Recognition");
        } else {
            System.out.println("No matching formula found. Closest matches: " + String.join(", ", fres.guesses));
        }
        System.out.println();
    }

    private void handleGestureRecognition() {
        System.out.print("Input (gesture keyword: wave, thumbs_up, clap): ");
        String input = scanner.nextLine().trim().toLowerCase();
        dashboard.incrementTotalScans();
        VisionModule.GestureResult gres = vision.recognizeGesture(input);
        if (gres.found) {
            System.out.println("Detected Gesture: " + gres.label);
            System.out.println("Interpreted Action: " + gres.action);
            dashboard.setLastUsedConcept(gres.label);
            dashboard.incrementFeature("Gesture Recognition");
        } else {
            System.out.println("Gesture not recognized. Known gestures: wave, thumbs_up, clap, point.");
        }
        System.out.println();
    }

    private void handleTranslation() {
        System.out.print("Input (word to translate): ");
        String input = scanner.nextLine().trim().toLowerCase();
        System.out.print("Target language (hi for Hindi, es for Spanish) [default: hi]: ");
        String lang = scanner.nextLine().trim().toLowerCase();
        if (lang.isEmpty()) lang = "hi";
        dashboard.incrementTotalScans();
        String translation = nlp.translateWord(input, lang);
        if (translation != null) {
            System.out.println("Original: " + input);
            System.out.println("Translation (" + lang + "): " + translation);
            dashboard.setLastUsedConcept("Translate: " + input);
            dashboard.incrementFeature("Translation");
        } else {
            System.out.println("Translation not available for that word or language.");
        }
        System.out.println();
    }

    // === VisionModule (simulated recognition) ===
    static class VisionModule {
        private final Map<String, String> objectDatabase = new HashMap<>();
        private final Map<String, FormulaInfo> formulaDatabase = new HashMap<>();
        private final Map<String, GestureInfo> gestureDatabase = new HashMap<>();

        VisionModule() {
            // populate object database (keyword -> canonical label)
            objectDatabase.put("plant", "Plant");
            objectDatabase.put("leaf", "Plant");
            objectDatabase.put("tree", "Tree");
            objectDatabase.put("cat", "Cat");
            objectDatabase.put("dog", "Dog");
            objectDatabase.put("bottle", "Bottle");
            objectDatabase.put("phone", "Mobile Phone");
            objectDatabase.put("book", "Book");
            objectDatabase.put("pen", "Pen");

            // formulas (string key variants -> FormulaInfo)
            formulaDatabase.put("f=ma", new FormulaInfo("Newton's Second Law", "Force = mass × acceleration."));
            formulaDatabase.put("e=mc^2", new FormulaInfo("Mass–Energy Equivalence (Einstein)", "Energy = mass × speed of light squared."));
            formulaDatabase.put("v=u+t*a", new FormulaInfo("Equation of Motion", "Final velocity = initial velocity + acceleration × time."));
            formulaDatabase.put("a^2+b^2=c^2", new FormulaInfo("Pythagorean Theorem", "In a right triangle, a² + b² = c²."));

            // gestures
            gestureDatabase.put("wave", new GestureInfo("Wave", "Greeting / hello"));
            gestureDatabase.put("thumbs_up", new GestureInfo("Thumbs Up", "Approval / good job"));
            gestureDatabase.put("clap", new GestureInfo("Clap", "Applause / well done"));
            gestureDatabase.put("point", new GestureInfo("Pointing", "Direct attention to an object"));
        }

        // Object recognition result
        static class Result {
            final boolean found;
            final String label;
            final List<String> guesses;

            Result(boolean found, String label, List<String> guesses) {
                this.found = found;
                this.label = label;
                this.guesses = guesses;
            }
        }

        Result recognizeObject(String input) {
            if (objectDatabase.containsKey(input)) {
                return new Result(true, objectDatabase.get(input), Collections.emptyList());
            } else {
                // find closest guesses by simple substring match or similarity
                List<String> guesses = objectDatabase.keySet().stream()
                        .filter(k -> k.contains(input) || input.contains(k))
                        .limit(3)
                        .collect(Collectors.toList());
                if (guesses.isEmpty()) {
                    // fallback: top 3 keys
                    guesses = new ArrayList<>(objectDatabase.keySet()).subList(0, Math.min(3, objectDatabase.size()));
                }
                return new Result(false, null, guesses);
            }
        }

        // Formula recognition result
        static class FormulaResult {
            final boolean found;
            final String name;
            final String explanation;
            final List<String> guesses;

            FormulaResult(boolean found, String name, String explanation, List<String> guesses) {
                this.found = found;
                this.name = name;
                this.explanation = explanation;
                this.guesses = guesses;
            }
        }

        FormulaResult recognizeFormula(String input) {
            String normalized = input.replaceAll("\\s+", "").toLowerCase();
            if (formulaDatabase.containsKey(normalized)) {
                FormulaInfo info = formulaDatabase.get(normalized);
                return new FormulaResult(true, info.name, info.explanation, Collections.emptyList());
            } else {
                // find closest matches by substring or partial match
                List<String> guesses = formulaDatabase.keySet().stream()
                        .filter(k -> k.contains(normalized) || normalized.contains(k))
                        .limit(3)
                        .collect(Collectors.toList());
                if (guesses.isEmpty()) {
                    guesses = new ArrayList<>(formulaDatabase.keySet()).subList(0, Math.min(3, formulaDatabase.size()));
                }
                return new FormulaResult(false, null, null, guesses);
            }
        }

        // Gesture recognition result
        static class GestureResult {
            final boolean found;
            final String label;
            final String action;

            GestureResult(boolean found, String label, String action) {
                this.found = found;
                this.label = label;
                this.action = action;
            }
        }

        GestureResult recognizeGesture(String input) {
            if (gestureDatabase.containsKey(input)) {
                GestureInfo info = gestureDatabase.get(input);
                return new GestureResult(true, info.label, info.action);
            } else {
                return new GestureResult(false, null, null);
            }
        }

        // helper classes for databases
        static class FormulaInfo {
            final String name;
            final String explanation;

            FormulaInfo(String name, String explanation) {
                this.name = name;
                this.explanation = explanation;
            }
        }

        static class GestureInfo {
            final String label;
            final String action;

            GestureInfo(String label, String action) {
                this.label = label;
                this.action = action;
            }
        }
    }

    // === NLP Module (simulated) ===
    static class NLPModule {
        private final Map<String, String> objectExplanations = new HashMap<>();
        private final Map<String, Map<String, String>> translations = new HashMap<>();

        NLPModule() {
            // explanations for objects
            objectExplanations.put("Plant", "A living organism that typically grows in soil and uses photosynthesis.");
            objectExplanations.put("Tree", "A large plant with a trunk and branches.");
            objectExplanations.put("Cat", "A small domesticated carnivorous mammal.");
            objectExplanations.put("Dog", "A domesticated carnivorous mammal, often kept as a pet.");
            objectExplanations.put("Bottle", "A container for holding liquids.");
            objectExplanations.put("Mobile Phone", "A portable telephone that can make and receive calls.");
            objectExplanations.put("Book", "A set of printed pages bound together.");
            objectExplanations.put("Pen", "An instrument for writing or drawing with ink.");

            // translations: word -> (lang -> translation)
            Map<String, String> hiTranslations = new HashMap<>();
            hiTranslations.put("plant", "पौधा");
            hiTranslations.put("cat", "बिल्ली");
            hiTranslations.put("dog", "कुत्ता");
            hiTranslations.put("bottle", "बोतल");
            hiTranslations.put("book", "किताब");
            hiTranslations.put("pen", "कलम");
            hiTranslations.put("hello", "नमस्ते");

            Map<String, String> esTranslations = new HashMap<>();
            esTranslations.put("plant", "planta");
            esTranslations.put("cat", "gato");
            esTranslations.put("dog", "perro");
            esTranslations.put("bottle", "botella");
            esTranslations.put("book", "libro");
            esTranslations.put("pen", "bolígrafo");
            esTranslations.put("hello", "hola");

            translations.put("hi", hiTranslations);
            translations.put("es", esTranslations);
        }

        String explainObject(String label) {
            return objectExplanations.getOrDefault(label, "No explanation available.");
        }

        String translateWord(String word, String lang) {
            Map<String, String> langMap = translations.get(lang);
            if (langMap != null) {
                return langMap.get(word);
            }
            return null;
        }
    }

    // === Dashboard (usage tracking) ===
    static class Dashboard {
        private int totalScans = 0;
        private final Map<String, Integer> featureCounts = new HashMap<>();
        private String lastUsedConcept = "-";

        void incrementTotalScans() {
            totalScans++;
        }

        void incrementFeature(String feature) {
            featureCounts.put(feature, featureCounts.getOrDefault(feature, 0) + 1);
        }

        void setLastUsedConcept(String concept) {
            lastUsedConcept = concept;
        }

        void printSummary() {
            System.out.println("Total Scans: " + totalScans);
            String mostUsed = getMostUsedFeature();
            System.out.println("Most Used Feature: " + (mostUsed == null ? "-" : mostUsed));
            System.out.println("Last Used Concept: " + lastUsedConcept);
            System.out.println("Feature Breakdown:");
            if (featureCounts.isEmpty()) {
                System.out.println(" No features were used.");
            } else {
                for (Map.Entry<String, Integer> e : featureCounts.entrySet()) {
                    System.out.println(" " + e.getKey() + ": " + e.getValue());
                }
            }
        }

        private String getMostUsedFeature() {
            if (featureCounts.isEmpty()) return null;
            return featureCounts.entrySet().stream()
                    .max(Comparator.comparingInt(Map.Entry::getValue))
                    .map(Map.Entry::getKey)
                    .orElse(null);
        }
    }
}

