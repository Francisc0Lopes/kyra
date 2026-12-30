
package org.example.kyraagent.cli;

import java.io.IOException;
import java.util.Scanner;

public class KyraCli {

    public static void main(String[] args) {

        KyraApiClient client = new KyraApiClient();

        String conversationId = null;

        try (Scanner scanner = new Scanner(System.in)) {

            System.out.println();
            System.out.println("==================================");
            System.out.println("       KYRA - AI ASSISTANT");
            System.out.println("==================================");
            System.out.println("Commands: /new | /exit");
            System.out.println();

            while (true) {

                System.out.print("You > ");

                if (!scanner.hasNextLine()) {
                    System.out.println();
                    System.out.println("Kyra > Goodbye!");
                    break;
                }

                String message = scanner.nextLine().trim();

                if (message.isEmpty()) {
                    continue;
                }

                if (message.equalsIgnoreCase("/exit")) {
                    System.out.println("Kyra > Goodbye!");
                    break;
                }

                if (message.equalsIgnoreCase("/new")) {
                    conversationId = null;
                    System.out.println("Kyra > New conversation started.");
                    continue;
                }

                try {

                    System.out.println();
                    System.out.print("Kyra > Thinking...");

                    KyraApiClient.ChatResult result =
                            client.sendMessage(message, conversationId);

                    conversationId = result.conversationId();

                    System.out.print("\r");
                    System.out.println("Kyra > " + result.response());

                    System.out.println();

                } catch (IOException e) {

                    System.out.println();
                    System.out.println("Connection error: " + e.getMessage());
                    System.out.println("Make sure the Spring Boot server is running.");

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                    System.out.println("Request interrupted.");
                    break;
                }
            }
        }
    }
}
