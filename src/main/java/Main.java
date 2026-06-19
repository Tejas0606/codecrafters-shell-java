import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
         System.out.print("$ ");

         Scanner sc = new Scanner(System.in);
         String inp = sc.nextLine();
         
         System.out.println(inp+": command not found");

         while (true) {
            System.out.print("$ ");

         Scanner sc = new Scanner(System.in);
         String inp = sc.nextLine();
         
         System.out.println(inp+": command not found");
         }
    }
}
