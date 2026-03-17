package controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RedesController {

    private String os() {
        return System.getProperty("os.name").toLowerCase();
    }

    private List<String> runCommand(List<String> command) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        List<String> lines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), Charset.defaultCharset()))) {
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    public void ip() {
        String os = os();
        try {
            List<String> output;
            if (os.contains("win")) {
                output = runCommand(Arrays.asList("cmd.exe", "/c", "ipconfig"));
                parseAndPrintWindowsIpconfig(output);
            } else {
                try {
                    output = runCommand(Arrays.asList("bash", "-lc", "ip addr"));
                    parseAndPrintLinuxIpAddr(output);
                } catch (IOException e) {
                    output = runCommand(Arrays.asList("bash", "-lc", "ifconfig"));
                    parseAndPrintLinuxIfconfig(output);
                }
            }
        } catch (Exception e) {
            System.err.println("Erro ao obter IP: " + e.getMessage());
        }
    }

    private void parseAndPrintWindowsIpconfig(List<String> lines) {
        Pattern ipPattern = Pattern.compile("\b(\d{1,3}\.){3}\d{1,3}\b");
        String adapter = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.length() == 0) continue;
            if (line.endsWith(":")) {
                adapter = line.substring(0, line.length() - 1).trim();
            } else if (line.toLowerCase().contains("ipv4")) {
                Matcher m = ipPattern.matcher(line);
                if (m.find() && adapter != null) {
                    System.out.println(adapter + " - IPv4: " + m.group());
                }
            }
        }
    }

    private void parseAndPrintLinuxIpAddr(List<String> lines) {
        String iface = null;
        Pattern hdr = Pattern.compile("^\d+:\s*([^:]+):");
        Pattern inet = Pattern.compile("\binet\s+(\d{1,3}(?:\.\d{1,3}){3})/\d+\b");
        for (String raw : lines) {
            String line = raw.trim();
            Matcher h = hdr.matcher(line);
            if (h.find()) {
                iface = h.group(1);
                continue;
            }
            if (line.contains("inet6")) continue;
            Matcher m = inet.matcher(line);
            if (m.find() && iface != null) {
                System.out.println(iface + " - IPv4: " + m.group(1));
            }
        }
    }

    private void parseAndPrintLinuxIfconfig(List<String> lines) {
        String iface = null;
        Pattern ifaceLine1 = Pattern.compile("^([A-Za-z0-9_.:-]+):\s");
        Pattern ifaceLine2 = Pattern.compile("^([A-Za-z0-9_.:-]+)\s");
        Pattern inet1 = Pattern.compile("\binet\s+(\d{1,3}(?:\.\d{1,3}){3})\b");
        Pattern inet2 = Pattern.compile("inet addr:(\d{1,3}(?:\.\d{1,3}){3})");
        for (String raw : lines) {
            String line = raw;
            String t = line.trim();
            if (t.length() == 0) continue;
            if (!line.startsWith(" ") && !line.startsWith("	")) {
                Matcher m1 = ifaceLine1.matcher(t);
                Matcher m2 = ifaceLine2.matcher(t);
                if (m1.find()) {
                    iface = m1.group(1);
                    continue;
                } else if (m2.find()) {
                    iface = m2.group(1);
                    continue;
                }
            }
            if (t.contains("inet6")) continue;
            Matcher a = inet1.matcher(t);
            Matcher b = inet2.matcher(t);
            if (a.find() && iface != null) {
                System.out.println(iface + " - IPv4: " + a.group(1));
            } else if (b.find() && iface != null) {
                System.out.println(iface + " - IPv4: " + b.group(1));
            }
        }
    }

    public void ping() {
        String os = os();
        try {
            List<String> output;
            if (os.contains("win")) {
                output = runCommand(Arrays.asList("cmd.exe", "/c", "ping", "-4", "-n", "10", "www.google.com.br"));
                printAverageFromPing(os, output);
            } else {
                output = runCommand(Arrays.asList("bash", "-lc", "ping -4 -c 10 www.google.com.br"));
                printAverageFromPing(os, output);
            }
        } catch (Exception e) {
            System.err.println("Erro no ping: " + e.getMessage());
        }
    }

    private void printAverageFromPing(String os, List<String> lines) {
        if (os.contains("win")) {
            Pattern avg = Pattern.compile("(Average|Média)\s*=\s*([\d.,]+)\s*ms", Pattern.CASE_INSENSITIVE);
            for (String line : lines) {
                Matcher m = avg.matcher(line);
                if (m.find()) {
                    String v = m.group(2).replace(',', '.');
                    System.out.println("Tempo médio: " + v + " ms");
                    return;
                }
            }
            // Fallback: compute from individual replies
            computeFallbackAverage(lines);
        } else {
            Pattern rtt = Pattern.compile("=\s*([\d.]+)/([\d.]+)/([\d.]+)/([\d.]+)\s*ms");
            for (String line : lines) {
                if (!line.contains("/") || !line.toLowerCase().contains("avg")) continue;
                Matcher m = rtt.matcher(line);
                if (m.find()) {
                    System.out.println("Tempo médio: " + m.group(2) + " ms");
                    return;
                }
            }
            computeFallbackAverage(lines);
        }
    }

    private void computeFallbackAverage(List<String> lines) {
        Pattern t = Pattern.compile("time[=<]\s*([\d.]+)\s*ms", Pattern.CASE_INSENSITIVE);
        double sum = 0.0;
        int n = 0;
        for (String line : lines) {
            Matcher m = t.matcher(line);
            if (m.find()) {
                try {
                    sum += Double.parseDouble(m.group(1));
                    n++;
                } catch (NumberFormatException ignored) {}
            }
        }
        if (n > 0) {
            System.out.println(String.format("Tempo médio: %.3f ms", (sum / n)));
        } else {
            System.out.println("Não foi possível calcular o tempo médio do ping.");
        }
    }
}