import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");

            String input = scanner.nextLine();

            if (input.equals("exit")) {
                break;
            }

            else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            }

            else if (input.startsWith("type ")) {
                String rem = input.substring(5);

                if (rem.equals("exit") ||
                    rem.equals("echo") ||
                    rem.equals("type")) {

                    System.out.println(rem + " is a shell builtin");
                } else {

                    String path = System.getenv("PATH");
                    String[] pathDirs = path.split(File.pathSeparator);

                    boolean found = false;

                    for (String dir : pathDirs) {
                        File file = new File(dir, rem);

                        if (file.exists() && file.canExecute()) {
                            System.out.println(
                                rem + " is " + file.getAbsolutePath()
                            );
                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        System.out.println(rem + ": not found");
                    }
                }
            }

            else {
                System.out.println(input + ": command not found");
            }
        }

        scanner.close();
    }
}
