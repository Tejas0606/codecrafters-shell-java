import java.util.*;
public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
       while (true) {
    System.out.print("$ ");

    String input = scanner.nextLine();
            if (input.equals("exit")) {
                break;
            } else if (input.startsWith("type ")) {
                String rem = input.substring(5);
                if (rem.equals("exit") || rem.equals("echo") || rem.equals("type"))
                    System.out.println(rem + " is a shell builtin");
                else System.out.println(rem + ": not found");
            } else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            } else {
                System.out.println(input + ": command not found");
            }


       }
    }
}

