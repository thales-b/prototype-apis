package fr.amu.idl.apis;

import fr.amu.idl.apis.service.EncryptionService;
import fr.amu.idl.apis.service.QrCodeService;
import org.springframework.beans.factory.annotation.Autowired;
import picocli.CommandLine;

import javax.crypto.SecretKey;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;

@CommandLine.Command(name = "apis-cli", mixinStandardHelpOptions = true)
public class ApisCli implements Runnable {

    @Override
    public void run() {
        System.out.println("Usage: apis-cli [upload|download|manage]");
    }

    public static void main(String[] args) {
        new CommandLine(new ApisCli())
                .addSubcommand("upload", new UploadCommand())
                .execute(args);
    }
}

@CommandLine.Command(name = "upload")
class UploadCommand implements Runnable {
    @CommandLine.Parameters(description = "File to upload")
    private File file;

    @Autowired
    private EncryptionService encryptionService;

    @Override
    public void run() {
        try {
            byte[] data = Files.readAllBytes(file.toPath());
            SecretKey key = encryptionService.generateKey();
            byte[] encrypted = encryptionService.encrypt(data, key);

            String base64Key = encryptionService.keyToBase64(key);

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/api/upload?key=" + base64Key))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(encrypted))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Response: " + response.body());
            System.out.println("Key: " + base64Key);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

@CommandLine.Command(name = "download")
class DownloadCommand implements Runnable {
    @CommandLine.Parameters(description = "Deposit ID")
    private Long id;
    @CommandLine.Parameters(description = "Key")
    private String keyBase64;

    @Autowired
    private EncryptionService encryptionService;
    @Override
    public void run() {
        try {
            SecretKey key = encryptionService.base64ToKey(keyBase64);

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/api/download/" + id + "?key=" + keyBase64))
                    .GET()
                    .build();

            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            byte[] decrypted = encryptionService.decrypt(response.body(), key);

            try (FileOutputStream fos = new FileOutputStream("deposit" + id)) {
                fos.write(decrypted);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

@CommandLine.Command(name = "manage")
class ManageCommand implements Runnable {
    @CommandLine.Parameters(description = "Deposit ID")
    private Long id;
    @CommandLine.Parameters(description = "Manage token")
    private String token;
    @CommandLine.Parameters(description = "Action: delete or renew")
    private String action;

    @Override
    public void run() {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/api/manage/" + id + "?token=" + token + "&action=" + action))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Manage response: " + response.statusCode() + " - " + response.body());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

