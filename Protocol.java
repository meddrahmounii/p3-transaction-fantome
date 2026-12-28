/** Contrat du TP : une requête = une ligne UTF-8 terminée par LF. */
public final class Protocol {
    public static final int PORT = 6200;

    public record Request(String type, String id, String from, String to, long amount) {}

    /** Retourne null si la ligne ne respecte pas le format. */
    public static Request parse(String line) {
        String[] p = line.split("\\|", -1);
        if (p.length == 2 && p[0].equals("BAL") && valid(p[1])) {
            return new Request("BAL", null, p[1], null, 0);
        }
        if (p.length == 5 && p[0].equals("TX") && valid(p[1]) && valid(p[2]) && valid(p[3])
                && p[4].matches("[0-9]{1,18}")) {
            long amount = Long.parseLong(p[4]);
            if (amount > 0) return new Request("TX", p[1], p[2], p[3], amount);
        }
        return null;
    }

    private static boolean valid(String field) {
        return field.matches("[A-Za-z0-9_]{1,32}");
    }
}
