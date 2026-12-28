import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Registre des comptes : exécution atomique, journal durable et reprise. */
public class Ledger {
    private record Entry(String from, String to, long amount, String reply) {}

    private final Map<String, Long> balances = new HashMap<>();
    private final Map<String, Entry> done = new HashMap<>();
    private final FileChannel journal;
    private final boolean crashAfterCommit;

    /** Règle de reprise : soldes initiaux puis relecture des lignes complètes du journal. */
    public Ledger(Path accounts, Path file, boolean crashAfterCommit) throws IOException {
        this.crashAfterCommit = crashAfterCommit;
        for (String line : Files.readAllLines(accounts)) {
            String[] p = line.trim().split("\\s+");
            balances.put(p[0], Long.parseLong(p[1]));
        }
        Files.createDirectories(file.getParent());
        journal = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        String text = Files.readString(file);
        // Une ligne sans LF final est une écriture interrompue : on la retire.
        String complete = text.substring(0, text.lastIndexOf('\n') + 1);
        journal.truncate(complete.getBytes(StandardCharsets.UTF_8).length);
        journal.position(journal.size());
        for (String line : complete.split("\n")) {
            if (line.isEmpty()) continue;
            // TX|id|source|destination|montant|solde_source|solde_destination
            String[] p = line.split("\\|");
            long amount = Long.parseLong(p[4]);
            balances.merge(p[2], -amount, Long::sum);
            balances.merge(p[3], amount, Long::sum);
            done.put(p[1], new Entry(p[2], p[3], amount, reply(p[1], p[2], p[3], p[5], p[6])));
        }
    }

    private static String reply(String id, String from, String to, Object fromBalance, Object toBalance) {
        return "OK|TX|" + id + "|" + from + "=" + fromBalance + "|" + to + "=" + toBalance;
    }

    public synchronized String balance(String account) {
        Long value = balances.get(account);
        return value == null ? "ERR|UNKNOWN_ACCOUNT" : "OK|BAL|" + account + "|" + value;
    }

    /** synchronized : le test d'unicité et la modification sont indissociables. */
    public synchronized String transfer(String id, String from, String to, long amount) {
        Entry old = done.get(id);
        if (old != null) {
            boolean same = old.from().equals(from) && old.to().equals(to) && old.amount() == amount;
            return same ? old.reply() : "ERR|ID_COLLISION";
        }
        if (!balances.containsKey(from) || !balances.containsKey(to)) return "ERR|UNKNOWN_ACCOUNT";
        if (from.equals(to)) return "ERR|SAME_ACCOUNT";
        if (balances.get(from) < amount) return "ERR|INSUFFICIENT_FUNDS";
        if (balances.get(to) > Long.MAX_VALUE - amount) return "ERR|OVERFLOW";

        long fromBalance = balances.get(from) - amount;
        long toBalance = balances.get(to) + amount;
        String line = String.join("|", "TX", id, from, to, "" + amount, "" + fromBalance, "" + toBalance) + "\n";
        try {
            ByteBuffer buffer = ByteBuffer.wrap(line.getBytes(StandardCharsets.UTF_8));
            while (buffer.hasRemaining()) journal.write(buffer);
            journal.force(true); // sur le disque AVANT de répondre
        } catch (IOException e) {
            Runtime.getRuntime().halt(2); // état incertain : la reprise tranchera
        }
        balances.put(from, fromBalance);
        balances.put(to, toBalance);
        String reply = reply(id, from, to, fromBalance, toBalance);
        done.put(id, new Entry(from, to, amount, reply));
        if (crashAfterCommit) {
            System.out.println("ARRÊT SIMULÉ après enregistrement de " + id);
            Runtime.getRuntime().halt(1);
        }
        return reply;
    }
}
