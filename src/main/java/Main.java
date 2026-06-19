import java.util.*;
public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        
        while (true) {
            System.out.print("$ ");
            String s = sc.next();
            if (s.equals("exit")) return;
            System.out.println(s + ": command not found");
        }
    }
}

