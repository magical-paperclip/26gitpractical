import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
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
					return line.substring(4).trim();
				}
			}
		}
		throw new IOException("KEY not found in .env file.");
	}

	public static void main(String[] args) {
		if (args.length < 2) {
			System.out.println("Usage: java ReversibleEncryptor <inputFile> <outputFile>");
			return;
		}

		String inputFile = args[0];
		String outputFile = args[1];

		try {
			String key = loadKey();
			byte[] keyBytes = key.getBytes();
			byte[] fileBytes;

			try (FileInputStream fis = new FileInputStream(inputFile)) {
				fileBytes = fis.readAllBytes();
			}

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
