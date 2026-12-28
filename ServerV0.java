import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Serveur du TP, complété par la persistance. Aucune authentification (V0). */
public class ServerV0 {
    public static void main(String[] args) throws IOException {
        boolean crash = args.length > 0 && args[0].equals("--crash-after-commit");
        Ledger ledger = new Ledger(Path.of("accounts.txt"), Path.of("logs", "journal.log"), crash);
        try (ServerSocket server = new ServerSocket(Protocol.PORT, 50, InetAddress.getLoopbackAddress())) {
            System.out.println("Serveur prêt sur le port " + Protocol.PORT);
            while (true) {
                Socket client = server.accept();
                new Thread(() -> serve(client, ledger)).start();
            }
        }
    }

    private static void serve(Socket client, Ledger ledger) {
        try (client;
             InputStream in = new BufferedInputStream(client.getInputStream());
             OutputStream out = client.getOutputStream()) {
            String line;
            while ((line = readLine(in)) != null) {
                Protocol.Request r = Protocol.parse(line);
                String reply = r == null ? "ERR|BAD_REQUEST"
                        : r.type().equals("BAL") ? ledger.balance(r.from())
                        : ledger.transfer(r.id(), r.from(), r.to(), r.amount());
                out.write((reply + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
        } catch (IOException e) {
            System.err.println("Erreur client : " + e.getMessage());
        }
    }

    /** Une ligne coupée avant LF n'est jamais exécutée ; taille limitée à 512 octets. */
    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') return bytes.toString(StandardCharsets.UTF_8);
            if (bytes.size() >= 511) throw new IOException("ligne trop longue");
            bytes.write(b);
        }
        return null;
    }
}
