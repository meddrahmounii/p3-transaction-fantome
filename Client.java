import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Client de test : chaque envoi et chaque réponse vont dans l'historique. */
public class Client {
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.out.println("Usage : java Client \"TX|id|source|destination|montant\"  ou  \"BAL|compte\"");
            return;
        }
        String request = args[0];
        record("SEND " + request);
        String reply = null;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), Protocol.PORT), 3000);
            socket.setSoTimeout(3000);
            socket.getOutputStream().write((request + "\n").getBytes(StandardCharsets.UTF_8));
            reply = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)).readLine();
        } catch (IOException e) {
            System.out.println("Erreur réseau : " + e.getMessage());
        }
        // Pas de réponse : état INCONNU, ce n'est pas un échec du virement.
        if (reply == null) reply = "UNKNOWN";
        record("RECV " + reply);
        System.out.println(reply);
    }

    private static void record(String line) throws IOException {
        Path history = Path.of("logs", "history.log");
        Files.createDirectories(history.getParent());
        Files.writeString(history, line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
