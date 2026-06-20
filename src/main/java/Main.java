import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static String cwd = System.getProperty("user.dir");

    static class Job {
        int id;
        Process process;
        String command;
        String status;

        Job(int id, Process process, String command, String status) {
            this.id = id;
            this.process = process;
            this.command = command;
            this.status = status;
        }
    }

    private static List<Job> jobsList = new ArrayList<>();

    private static void reapJobs(java.io.PrintWriter outWriter, boolean printRunning) {
        synchronized (jobsList) {
            int numJobs = jobsList.size();
            List<Job> toRemove = new ArrayList<>();
            for (int i = 0; i < numJobs; i++) {
                Job job = jobsList.get(i);
                char marker = ' ';
                if (i == numJobs - 1) {
                    marker = '+';
                } else if (i == numJobs - 2) {
                    marker = '-';
                }

                if (!job.process.isAlive()) {
                    String cmdDisplay = job.command.trim();
                    if (cmdDisplay.endsWith("&")) {
                        cmdDisplay = cmdDisplay.substring(0, cmdDisplay.length() - 1).trim();
                    }
                    String statusFormatted = String.format("%-24s", "Done");
                    String line = "[" + job.id + "]" + marker + "  " + statusFormatted + cmdDisplay;
                    if (outWriter != null) {
                        outWriter.println(line);
                    } else {
                        System.out.println(line);
                    }
                    toRemove.add(job);
                } else if (printRunning) {
                    String statusFormatted = String.format("%-24s", job.status);
                    String line = "[" + job.id + "]" + marker + "  " + statusFormatted + job.command;
                    if (outWriter != null) {
                        outWriter.println(line);
                    } else {
                        System.out.println(line);
                    }
                }
            }
            jobsList.removeAll(toRemove);
        }
    }

    private static List<String> parseArguments(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder currentArg = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inArg = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (inSingleQuote) {
                if (c == '\'') {
                    inSingleQuote = false;
                } else {
                    currentArg.append(c);
                }
                inArg = true;
            } else if (inDoubleQuote) {
                if (c == '\"') {
                    inDoubleQuote = false;
                } else if (c == '\\') {
                    if (i + 1 < input.length()) {
                        char next = input.charAt(i + 1);
                        if (next == '\"' || next == '\\' || next == '$' || next == '`') {
                            currentArg.append(next);
                            i++;
                        } else {
                            currentArg.append(c);
                        }
                    } else {
                        currentArg.append(c);
                    }
                } else {
                    currentArg.append(c);
                }
                inArg = true;
            } else {
                if (c == '\'') {
                    inSingleQuote = true;
                    inArg = true;
                } else if (c == '\"') {
                    inDoubleQuote = true;
                    inArg = true;
                } else if (c == '\\') {
                    if (i + 1 < input.length()) {
                        currentArg.append(input.charAt(++i));
                        inArg = true;
                    }
                } else if (Character.isWhitespace(c)) {
                    if (inArg) {
                        args.add(currentArg.toString());
                        currentArg.setLength(0);
                        inArg = false;
                    }
                } else {
                    currentArg.append(c);
                    inArg = true;
                }
            }
        }

        if (inArg) {
            args.add(currentArg.toString());
        }

        return args;
    }

    static class Redirection {
        String outputFile = null;
        boolean appendOutput = false;
        String errorFile = null;
        boolean appendError = false;
    }

    private static Redirection extractRedirections(List<String> cmdArgs) {
        Redirection red = new Redirection();
        for (int i = 0; i < cmdArgs.size(); i++) {
            String arg = cmdArgs.get(i);
            if (arg.equals(">") || arg.equals("1>")) {
                if (i + 1 < cmdArgs.size()) {
                    red.outputFile = cmdArgs.get(i + 1);
                    red.appendOutput = false;
                    cmdArgs.remove(i + 1);
                    cmdArgs.remove(i);
                    i = -1;
                }
            } else if (arg.equals(">>") || arg.equals("1>>")) {
                if (i + 1 < cmdArgs.size()) {
                    red.outputFile = cmdArgs.get(i + 1);
                    red.appendOutput = true;
                    cmdArgs.remove(i + 1);
                    cmdArgs.remove(i);
                    i = -1;
                }
            } else if (arg.equals("2>")) {
                if (i + 1 < cmdArgs.size()) {
                    red.errorFile = cmdArgs.get(i + 1);
                    red.appendError = false;
                    cmdArgs.remove(i + 1);
                    cmdArgs.remove(i);
                    i = -1;
                }
            } else if (arg.equals("2>>")) {
                if (i + 1 < cmdArgs.size()) {
                    red.errorFile = cmdArgs.get(i + 1);
                    red.appendError = true;
                    cmdArgs.remove(i + 1);
                    cmdArgs.remove(i);
                    i = -1;
                }
            }
        }
        return red;
    }

    private static void setupRedirections(ProcessBuilder pb, Redirection red) {
        if (red.outputFile != null) {
            try {
                new File(red.outputFile).getAbsoluteFile().getParentFile().mkdirs();
                if (red.appendOutput) {
                    pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(red.outputFile)));
                } else {
                    pb.redirectOutput(new File(red.outputFile));
                }
            } catch (Exception e) {}
        } else {
            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        }

        if (red.errorFile != null) {
            try {
                new File(red.errorFile).getAbsoluteFile().getParentFile().mkdirs();
                if (red.appendError) {
                    pb.redirectError(ProcessBuilder.Redirect.appendTo(new File(red.errorFile)));
                } else {
                    pb.redirectError(new File(red.errorFile));
                }
            } catch (Exception e) {}
        } else {
            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        }
    }

    private static boolean isBuiltin(String command) {
        return command.equals("exit") || command.equals("echo") || command.equals("type") ||
               command.equals("pwd") || command.equals("cd") || command.equals("jobs");
    }

    private static void executeBuiltin(String command, List<String> cmdArgs, java.io.InputStream in, java.io.PrintStream out, java.io.PrintStream err) {
        if (command.equals("exit")) {
            // Handled in main loop for shell exit; does nothing in pipeline threads (subshell exit)
        } else if (command.equals("pwd")) {
            out.println(cwd);
        } else if (command.equals("jobs")) {
            java.io.PrintWriter pw = new java.io.PrintWriter(out, true);
            synchronized (jobsList) {
                reapJobs(pw, true);
            }
        } else if (command.equals("cd")) {
            if (cmdArgs.size() < 2) return;
            String path = cmdArgs.get(1);
            try {
                if (path.equals("~")) {
                    cwd = System.getenv("HOME");
                } else {
                    File dir = new File(path);
                    if (!dir.isAbsolute()) dir = new File(cwd, path);
                    if (dir.exists() && dir.isDirectory()) {
                        cwd = dir.getCanonicalPath();
                    } else {
                        err.println("cd: " + path + ": No such file or directory");
                    }
                }
            } catch (Exception e) {}
        } else if (command.equals("echo")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < cmdArgs.size(); i++) {
                sb.append(cmdArgs.get(i));
                if (i < cmdArgs.size() - 1) sb.append(" ");
            }
            out.println(sb.toString());
        } else if (command.equals("type")) {
            if (cmdArgs.size() < 2) return;
            String rem = cmdArgs.get(1);
            if (isBuiltin(rem)) {
                out.println(rem + " is a shell builtin");
            } else {
                File executable = getExecutable(rem);
                if (executable != null) out.println(rem + " is " + executable.getAbsolutePath());
                else out.println(rem + ": not found");
            }
        }
    }

    private static File getExecutable(String command) {
        File commandFile = new File(command);
        if (commandFile.isAbsolute() || command.contains("/") || command.contains(File.separator)) {
            if (commandFile.exists() && commandFile.canExecute()) {
                return commandFile;
            }
        }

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
            reapJobs(null, false);
            System.out.print("$ ");

            String input = scanner.nextLine();
            List<String> cmdArgs = parseArguments(input);

            if (cmdArgs.isEmpty()) {
                continue;
            }

            boolean isBackground = false;
            if (cmdArgs.get(cmdArgs.size() - 1).equals("&")) {
                isBackground = true;
                cmdArgs.remove(cmdArgs.size() - 1);
            }

            if (cmdArgs.isEmpty()) {
                continue;
            }

            String command = cmdArgs.get(0);

            int pipeIdx = -1;
            for (int i = 0; i < cmdArgs.size(); i++) {
                if (cmdArgs.get(i).equals("|")) {
                    pipeIdx = i;
                    break;
                }
            }

            if (pipeIdx != -1) {
                List<List<String>> stages = new ArrayList<>();
                List<String> currentStageArgs = new ArrayList<>();
                for (String arg : cmdArgs) {
                    if (arg.equals("|")) {
                        stages.add(currentStageArgs);
                        currentStageArgs = new ArrayList<>();
                    } else {
                        currentStageArgs.add(arg);
                    }
                }
                stages.add(currentStageArgs);

                int nStages = stages.size();
                java.io.InputStream lastIn = System.in;
                List<Thread> stageThreads = new ArrayList<>();

                for (int i = 0; i < nStages; i++) {
                    final int stageIdx = i;
                    final List<String> stageArgsFull = new ArrayList<>(stages.get(i));
                    final Redirection red = extractRedirections(stageArgsFull);
                    final boolean isBuiltinCmd = stageArgsFull.size() > 0 && isBuiltin(stageArgsFull.get(0));
                    final String cmdName = stageArgsFull.size() > 0 ? stageArgsFull.get(0) : "";
                    final File exe = isBuiltinCmd ? null : getExecutable(cmdName);

                    if (stageArgsFull.isEmpty() || (!isBuiltinCmd && exe == null)) {
                        if (!stageArgsFull.isEmpty()) System.out.println(cmdName + ": command not found");
                        break;
                    }

                    final java.io.InputStream stageIn = lastIn;
                    java.io.PipedOutputStream stageOutPout = null;
                    java.io.InputStream nextLastIn = null;

                    if (i < nStages - 1) {
                        stageOutPout = new java.io.PipedOutputStream();
                        nextLastIn = new java.io.PipedInputStream(stageOutPout);
                    }
                    final java.io.PipedOutputStream finalStageOutPout = stageOutPout;

                    Thread stageThread = new Thread(() -> {
                        try {
                            java.io.PrintStream targetOut;
                            boolean closeTargetOut = false;
                            
                            if (finalStageOutPout != null) {
                                // Pipe to next stage
                                targetOut = new java.io.PrintStream(finalStageOutPout, true);
                                closeTargetOut = true;
                                // But if redirection is present, it overrides the pipe
                                if (red.outputFile != null) {
                                    try {
                                        new File(red.outputFile).getAbsoluteFile().getParentFile().mkdirs();
                                        java.io.PrintStream redOut = new java.io.PrintStream(new java.io.FileOutputStream(red.outputFile, red.appendOutput), true);
                                        targetOut = redOut;
                                        closeTargetOut = true;
                                    } catch (Exception e) {}
                                }
                            } else {
                                // Final stage, use shell stdout or redirected file
                                targetOut = System.out;
                                if (red.outputFile != null) {
                                    try {
                                        new File(red.outputFile).getAbsoluteFile().getParentFile().mkdirs();
                                        targetOut = new java.io.PrintStream(new java.io.FileOutputStream(red.outputFile, red.appendOutput), true);
                                        closeTargetOut = true;
                                    } catch (Exception e) {}
                                }
                            }

                            if (isBuiltinCmd) {
                                executeBuiltin(cmdName, stageArgsFull, stageIn, targetOut, System.err);
                            } else {
                                ProcessBuilder pb = new ProcessBuilder(stageArgsFull).directory(new File(cwd));
                                setupRedirections(pb, red);
                                if (stageIn != System.in) pb.redirectInput(ProcessBuilder.Redirect.PIPE);
                                if (targetOut != System.out || red.outputFile != null) pb.redirectOutput(ProcessBuilder.Redirect.PIPE);

                                Process p = pb.start();
                                // Handle stdin from prev stage
                                if (stageIn != System.in) {
                                    new Thread(() -> {
                                        try (java.io.OutputStream os = p.getOutputStream()) {
                                            byte[] buf = new byte[8192];
                                            int n;
                                            while ((n = stageIn.read(buf)) != -1) { os.write(buf, 0, n); os.flush(); }
                                        } catch (Exception e) {}
                                    }).start();
                                }
                                // Handle stdout to next stage / file
                                if (pb.redirectOutput() == ProcessBuilder.Redirect.PIPE) {
                                    try (java.io.InputStream is = p.getInputStream()) {
                                        byte[] buf = new byte[8192];
                                        int n;
                                        while ((n = is.read(buf)) != -1) { targetOut.write(buf, 0, n); targetOut.flush(); }
                                    } catch (Exception e) {}
                                }
                                p.waitFor();
                            }
                            if (closeTargetOut) targetOut.close();
                            if (stageIn != System.in) stageIn.close();
                        } catch (Exception e) {}
                    });
                    stageThreads.add(stageThread);
                    stageThread.start();
                    lastIn = nextLastIn;
                }

                if (!isBackground) {
                    for (Thread t : stageThreads) try { t.join(); } catch (Exception e) {}
                }
                continue;
            }

            Redirection redirection = extractRedirections(cmdArgs);
            String outputFile = redirection.outputFile;
            boolean appendOutput = redirection.appendOutput;
            String errorFile = redirection.errorFile;
            boolean appendError = redirection.appendError;

            if (outputFile != null) {
                try {
                    File file = new File(outputFile).getAbsoluteFile();
                    if (file.getParentFile() != null) file.getParentFile().mkdirs();
                    if (!appendOutput) new java.io.FileOutputStream(file).close();
                    else new java.io.FileOutputStream(file, true).close();
                } catch (Exception e) {}
            }
            if (errorFile != null) {
                try {
                    File file = new File(errorFile).getAbsoluteFile();
                    if (file.getParentFile() != null) file.getParentFile().mkdirs();
                    if (!appendError) new java.io.FileOutputStream(file).close();
                    else new java.io.FileOutputStream(file, true).close();
                } catch (Exception e) {}
            }

            if (isBuiltin(command)) {
                if (command.equals("exit")) break;

                java.io.PrintStream out = System.out;
                java.io.PrintStream err = System.err;
                java.io.FileOutputStream outFos = null;
                java.io.FileOutputStream errFos = null;

                try {
                    if (outputFile != null) {
                        outFos = new java.io.FileOutputStream(outputFile, appendOutput);
                        out = new java.io.PrintStream(outFos, true);
                    }
                    if (errorFile != null) {
                        errFos = new java.io.FileOutputStream(errorFile, appendError);
                        err = new java.io.PrintStream(errFos, true);
                    }
                    executeBuiltin(command, cmdArgs, System.in, out, err);
                } catch (Exception e) {
                } finally {
                    if (outFos != null) { try { outFos.close(); } catch (Exception e) {} }
                    if (errFos != null) { try { errFos.close(); } catch (Exception e) {} }
                }
                continue;
            }

            else {
                File executable = getExecutable(command);
                if (executable != null) {
                    ProcessBuilder pb = new ProcessBuilder(cmdArgs)
                            .directory(new File(cwd));

                    Redirection red = new Redirection();
                    red.outputFile = outputFile;
                    red.appendOutput = appendOutput;
                    red.errorFile = errorFile;
                    red.appendError = appendError;

                    setupRedirections(pb, red);

                    Process process = pb.start();

                    if (isBackground) {
                        int jobId;
                        if (jobsList.isEmpty()) {
                            jobId = 1;
                        } else {
                            int maxId = 0;
                            for (Job j : jobsList) {
                                if (j.id > maxId) {
                                    maxId = j.id;
                                }
                            }
                            jobId = maxId + 1;
                        }
                        jobsList.add(new Job(jobId, process, input, "Running"));
                        System.out.println("[" + jobId + "] " + process.pid());
                    } else {
                        process.waitFor();
                    }
                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }

        scanner.close();
    }
}