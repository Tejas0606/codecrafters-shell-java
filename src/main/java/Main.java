import java.io.File;
import java.util.Scanner;

public class Main {

    private static String cwd = System.getProperty("user.dir");

    private static File getExecutable(String command) {
        String path = System.getenv("PATH");

        if (path == null) {
            return null;
        }

        String[] pathDirs = path.split(File.pathSeparator);

        for (String dir : pathDirs) {
            File file = new File(dir, command);

            if (file.exists() && file.canExecute()) {
                return file;
            }
        }

        return null;
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");

            String input = scanner.nextLine();

            if (input.equals("exit")) {
                break;
            }

            else if (input.equals("pwd")) {
                System.out.println(cwd);
            }

            else if (input.startsWith("cd ")) {
                String path = input.substring(3);

                if (path.equals("~")) {
                    cwd = System.getenv("HOME");
                } else {
                    File dir = new File(path);
                    if (!dir.isAbsolute()) {
                        dir = new File(cwd, path);
                    }

                    if (dir.exists() && dir.isDirectory()) {
                        cwd = dir.getCanonicalPath();
                    } else {
                        System.out.println("cd: " + path + ": No such file or directory");
                    }
                }
            }

            else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            }

            else if (input.startsWith("type ")) {
                String rem = input.substring(5);

                if (rem.equals("exit")
                        || rem.equals("echo")
                        || rem.equals("type")
                        || rem.equals("pwd")
                        || rem.equals("cd")) {

                    System.out.println(rem + " is a shell builtin");
                } else {
                    File executable = getExecutable(rem);

                    if (executable != null) {
                        System.out.println(rem + " is " + executable.getAbsolutePath());
                    } else {
                        System.out.println(rem + ": not found");
                    }
                }
            }

            else {
                String cmd = input.split(" ")[0];

                if (getExecutable(cmd) != null) {
                    Process process = new ProcessBuilder(input.split(" "))
                            .directory(new File(cwd))
                            .start();

                    process.getInputStream().transferTo(System.out);
                    process.waitFor();
                } else {
                    System.out.println(cmd + ": command not found");
                }
            }
        }

        scanner.close();
    }
}