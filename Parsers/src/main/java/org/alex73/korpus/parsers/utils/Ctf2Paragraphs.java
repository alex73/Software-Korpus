package org.alex73.korpus.parsers.utils;

import com.google.gson.Gson;
import org.alex73.korpus.base.Ctf;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Канвертуе .ctf файлы ў спіс параграфаў, то бок у агульны тэкст, дзе 1 радок - 1 параграф.
 */
public class Ctf2Paragraphs {
    static final Pattern RE_SUBCORPUS_NAME = Pattern.compile("[0-9]+\\.(.+)\\.zip");
    static List<Pattern> RE_SKIP_SUBCORPUS = List.of("skaryna", "dyjalektny", "hukavy\\..+").stream().map(s -> Pattern.compile(s)).toList();

    static final Path OUT = Path.of("/tmp/korpus.txt");
    static BufferedWriter writer;

    public static void main(String[] args) throws Exception {
        Files.deleteIfExists(OUT);
        writer = Files.newBufferedWriter(OUT);
        for (Path f : Files.list(Path.of(".")).sorted().toList()) {
            if (!f.getFileName().toString().endsWith(".zip")) {
                continue;
            }
            processZip(f);
        }
        writer.close();
    }

    static void processZip(Path f) throws Exception {
        Matcher m = RE_SUBCORPUS_NAME.matcher(f.getFileName().toString());
        if (!m.matches()) {
            throw new Exception("Wrong zip file name: " + f);
        }
        String subcorpus = m.group(1);
        for (Pattern re : RE_SKIP_SUBCORPUS) {
            if (re.matcher(subcorpus).matches()) {
                return;
            }
        }

        System.out.println("Read " + f);
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(f))) {
            ZipEntry zipEntry = null;
            while ((zipEntry = zip.getNextEntry()) != null) {
                if (!zipEntry.getName().endsWith(".ctf")) {
                    throw new Exception("Wrong file name: " + f + "!" + zipEntry.getName());
                }

                process(subcorpus, zip.readAllBytes());
            }
        }
    }

    static void process(String subcorpus, byte[] file) throws Exception {
        Ctf data = new Gson().fromJson(new String(file, StandardCharsets.UTF_8), Ctf.class);
        for (Ctf.Language lang : data.languages) {
            if (lang.lang.equals("bel")) {
                for (Ctf.Page page : lang.pages) {
                    for (String paragraph : page.paragraphs) {
                        writer.write(paragraph);
                        writer.write('\n');
                    }
                }
            }
        }
    }
}
