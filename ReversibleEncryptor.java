import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Scanner;

/**
 * ReversibleEncryptor utility for FRC Team 2473 telemetry.
 * Applies symmetric XOR byte cipher using key from .env file.
 */
public class ReversibleEncryptor {

	private static String loadKey() throws IOException {
		File envFile = new File(".env");
		if (!envFile.exists()) {
			throw new IOException("Missing .env file. Please create .env with KEY=<password>");
		}
		try (Scanner scanner = new Scanner(envFile)) {
			while (scanner.hasNextLine()) {
				String line = scanner.nextLine().trim();
				if (line.startsWith("KEY=")) {
					String key = line.substring(4).trim();
					if (key.isEmpty()) {
						throw new IOException("KEY cannot be empty in .env");
					}
					return key;
				}
			}
		}
		throw new IOException("KEY not found in .env file.");
	}

	public static void main(String[] args) {
		if (args.length < 2) {
			System.out.println("Usage: java ReversibleEncryptor <inputFile> <outputFile>");
			System.exit(1);
		}

		String inputFile = args[0];
		String outputFile = args[1];

		try {
			String key = loadKey();
			byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
			byte[] fileBytes = Files.readAllBytes(new File(inputFile).toPath());

			byte[] processedBytes = new byte[fileBytes.length];
			for (int i = 0; i < fileBytes.length; i++) {
				processedBytes[i] = (byte) (fileBytes[i] ^ keyBytes[i % keyBytes.length]);
			}

			try (FileOutputStream fos = new FileOutputStream(outputFile)) {
				fos.write(processedBytes);
			}

			System.out.println("Successfully processed " + inputFile + " -> " + outputFile);
		} catch (IOException e) {
			System.err.println("Error: " + e.getMessage());
			System.exit(1);
		}
	}
}
