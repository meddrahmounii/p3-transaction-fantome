import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Contrôleur indépendant : n'utilise ni Ledger ni Protocol. */
public class Controller {
    private static int errors = 0;

    public static void main(String[] args) throws IOException {
        Map<String, Long> balances = new TreeMap<>();
        for (String line : Files.readAllLines(Path.of("accounts.txt"))) {
            String[] p = line.trim().split("\\s+");
            balances.put(p[0], Long.parseLong(p[1]));
        }
        long initialTotal = sum(balances);

        Set<String> requests = new HashSet<>();
        List<String> replies = new ArrayList<>();
        Map<String, Long> announced = new HashMap<>(); // dernier solde annoncé par compte
        for (String line : Files.readAllLines(Path.of("logs", "history.log"))) {
            String text = line.substring(5);
            if (line.startsWith("SEND ")) requests.add(text);
            else if (text.startsWith("OK|TX|")) replies.add(text);
            else if (text.startsWith("OK|BAL|")) {
                String[] p = text.split("\\|");
                announced.put(p[2], Long.parseLong(p[3]));
            }
        }

        Set<String> ids = new HashSet<>();
        Set<String> committed = new HashSet<>(); // réponses justifiées par le journal
        for (String line : Files.readAllLines(Path.of("logs", "journal.log"))) {
            System.out.println("Journal : " + line);
            String[] p = line.split("\\|");
            String id = p[1];
            long amount = Long.parseLong(p[4]);
            if (!ids.add(id)) error("identifiant débité deux fois : " + id);
            if (!requests.contains(String.join("|", "TX", id, p[2], p[3], p[4]))) {
                error("effet sans demande correspondante : " + id);
            }
            balances.merge(p[2], -amount, Long::sum);
            balances.merge(p[3], amount, Long::sum);
            if (balances.get(p[2]) < 0) error("solde négatif après " + id);
            if (balances.get(p[2]) != Long.parseLong(p[5]) || balances.get(p[3]) != Long.parseLong(p[6])) {
                error("soldes du journal faux pour " + id);
            }
            committed.add("OK|TX|" + id + "|" + p[2] + "=" + p[5] + "|" + p[3] + "=" + p[6]);
        }

        for (String reply : replies) {
            if (!committed.contains(reply)) error("succès annoncé absent du journal : " + reply);
        }
        if (sum(balances) != initialTotal) error("total non conservé");
        System.out.println("Soldes recalculés : " + balances + " (total " + sum(balances) + ")");
        if (announced.isEmpty()) error("aucun solde du serveur : envoyer BAL|compte");
        announced.forEach((account, value) -> {
            if (!value.equals(balances.get(account))) error("solde annoncé différent pour " + account + " : " + value);
        });

        System.out.println(errors == 0 ? "CONFORME" : "NON CONFORME (" + errors + " erreur(s))");
        System.exit(errors == 0 ? 0 : 1);
    }

    private static long sum(Map<String, Long> balances) {
        return balances.values().stream().mapToLong(Long::longValue).sum();
    }

    private static void error(String message) {
        errors++;
        System.out.println("ERREUR : " + message);
    }
}
