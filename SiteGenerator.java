package org.gauntlet.app.tools;

import org.gauntlet.app.BuildInfo;
import org.gauntlet.app.design.Theme;
import org.gauntlet.core.problem.Category;
import org.gauntlet.core.problem.Problem;
import org.gauntlet.core.problem.ProblemRegistry;
import org.gauntlet.core.problem.Tier;
import org.gauntlet.core.variant.Question;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The project's static website, generated from the catalog: {@code --site [out] [docs]}. Three pages (catalog,
 * screenshot gallery, downloads) and one stylesheet built from the Mission and Blueprint theme tokens, markup and CSS
 * only, with the app's own fonts. Screenshots and the hero animation are copied from {@code docs}. Download links
 * point at the repository's releases through {@link #REPO}, a placeholder until the project has a public home.
 */
public final class SiteGenerator {
    private SiteGenerator() {}

    /** Placeholder repository URL; replace it (and the same placeholder in the README) once the repository is public. */
    public static final String REPO = "https://github.com/OWNER/physics-gauntlet";

    /** Gallery entries: path under docs/screenshots, caption. */
    static final List<String[]> GALLERY = List.of(
            new String[] {"shell/home-sky-mission.png", "The sky map: every problem as a star, grouped by topic"},
            new String[] {"problem/satellite-answer-convergence-mission.png", "A problem: live simulation, answer check and convergence study"},
            new String[] {"problem/doublependulum-verify-phase-mission.png", "Self-checks and phase portraits"},
            new String[] {"gauntlet/hub-mission.png", "Gauntlet: practice, daily, mock exam and boss rush"},
            new String[] {"gauntlet/run-daily-mission.png", "A run: fresh variant, hints that cost score, the timer"},
            new String[] {"gauntlet/results-mission.png", "Results: band per answer and the likely slip"},
            new String[] {"gauntlet/profile-mission.png", "Profile: mastery with its uncertainty, trends and misses"},
            new String[] {"forge/editor-mission.png", "Problem Forge: write a Lagrangian, get the equations of motion"},
            new String[] {"forge/derived-verify-mission.png", "A derived system, running and verified"},
            new String[] {"problem/ladder-control-signals-blueprint.png", "Blueprint, the light theme"},
            new String[] {"problem/ladder-control-signals-high-contrast.png", "High contrast"});

    private static final String[] FONTS = {"IBMPlexSans-Regular.ttf", "IBMPlexSans-SemiBold.ttf", "IBMPlexMono-Regular.ttf",
            "ChakraPetch-SemiBold.ttf", "OFL-IBMPlexSans.txt", "OFL-IBMPlexMono.txt", "OFL-ChakraPetch.txt"};

    public static void generate(ProblemRegistry reg, Path out, Path docs) throws IOException {
        Files.createDirectories(out.resolve("img"));
        Files.createDirectories(out.resolve("fonts"));
        for (String f : FONTS) {
            try (InputStream in = SiteGenerator.class.getResourceAsStream("/org/gauntlet/app/fonts/" + f)) {
                if (in == null) throw new IOException("missing font resource " + f);
                Files.copy(in, out.resolve("fonts").resolve(f), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        boolean hero = copy(docs.resolve("media/hero.gif"), out.resolve("img/hero.gif"));
        List<String[]> gallery = new ArrayList<>();
        for (String[] g : GALLERY) {
            String name = g[0].replace('/', '-');
            if (copy(docs.resolve("screenshots").resolve(g[0]), out.resolve("img").resolve(name))) gallery.add(new String[] {name, g[1]});
        }
        Files.writeString(out.resolve("style.css"), css(), StandardCharsets.UTF_8);
        Files.writeString(out.resolve("index.html"), page("Catalog", "index", catalog(reg, hero)), StandardCharsets.UTF_8);
        Files.writeString(out.resolve("gallery.html"), page("Gallery", "gallery", gallery(gallery)), StandardCharsets.UTF_8);
        Files.writeString(out.resolve("download.html"), page("Download", "download", downloads()), StandardCharsets.UTF_8);
    }

    private static boolean copy(Path from, Path to) throws IOException {
        if (!Files.isRegularFile(from)) return false;
        Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    // ------------------------------------------------------------------------------------------------- pages

    private static String page(String title, String current, String body) {
        StringBuilder nav = new StringBuilder();
        for (String[] l : new String[][] {{"index", "Catalog"}, {"gallery", "Gallery"}, {"download", "Download"}}) {
            nav.append("<a href=\"").append(l[0]).append(".html\"").append(l[0].equals(current) ? " aria-current=\"page\"" : "")
                    .append('>').append(l[1]).append("</a>");
        }
        return "<!doctype html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<title>" + esc(title) + " · Physics Gauntlet</title>\n<link rel=\"stylesheet\" href=\"style.css\">\n</head>\n<body>\n"
                + "<header class=\"top\"><a class=\"brand\" href=\"index.html\">Physics Gauntlet</a><nav>" + nav + "</nav></header>\n"
                + "<main>\n" + body + "</main>\n"
                + "<footer>Version " + esc(BuildInfo.current().version()) + ". Works fully offline: no network calls, accounts or "
                + "telemetry. Fonts: IBM Plex and Chakra Petch, SIL Open Font License 1.1 (<a href=\"fonts/OFL-IBMPlexSans.txt\">text</a>).</footer>\n"
                + "</body>\n</html>\n";
    }

    static String catalog(ProblemRegistry reg, boolean hero) {
        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"hero\">\n<div>\n<h1>Physics, solved by hand, checked by simulation</h1>\n")
                .append("<p>").append(reg.all().size()).append(" hard problems, each with a live simulation, an answer check and ")
                .append("self-checks that verify the simulation against theory. Gauntlet mode draws fresh variants with verified ")
                .append("answer keys, hints that cost score, and progress you can see.</p>\n")
                .append("<p><a class=\"button\" href=\"download.html\">Download</a> <a class=\"button secondary\" href=\"gallery.html\">Gallery</a></p>\n</div>\n");
        if (hero) sb.append("<img src=\"img/hero.gif\" alt=\"The app: a problem with its live simulation\" width=\"640\">\n");
        sb.append("</section>\n");
        for (Category c : Category.values()) {
            List<Problem> ps = reg.all().stream().filter(p -> p.category() == c).toList();
            if (ps.isEmpty()) continue;
            sb.append("<h2>").append(esc(c.label())).append("</h2>\n<table>\n<thead><tr><th>Problem</th><th>Source</th>")
                    .append("<th class=\"num\">Gauntlet questions</th></tr></thead>\n<tbody>\n");
            for (Problem p : ps) {
                int questions = p.variants() == null ? 0 : p.variants().questions().size();
                int hardest = p.variants() == null ? 0 : p.variants().questions().stream().mapToInt(Question::difficulty).max().orElse(0);
                sb.append("<tr><td><strong>").append(p.tier() == Tier.LEGENDARY ? "★ " : "").append(esc(p.title())).append("</strong><br>")
                        .append("<span class=\"muted\">").append(esc(p.summary())).append("</span></td>")
                        .append("<td>").append(esc(p.attribution().display())).append("</td>")
                        .append("<td class=\"num\">").append(questions).append(questions > 0 ? " · up to " + "●".repeat(hardest) : "")
                        .append("</td></tr>\n");
            }
            sb.append("</tbody>\n</table>\n");
        }
        return sb.toString();
    }

    static String gallery(List<String[]> shots) {
        StringBuilder sb = new StringBuilder("<h1>Gallery</h1>\n<p class=\"muted\">Every screenshot is rendered by the app itself "
                + "(<code>--shots</code>), deterministically.</p>\n<div class=\"grid\">\n");
        for (String[] s : shots) {
            sb.append("<figure><a href=\"img/").append(esc(s[0])).append("\"><img src=\"img/").append(esc(s[0]))
                    .append("\" alt=\"").append(esc(s[1])).append("\" loading=\"lazy\"></a><figcaption>").append(esc(s[1]))
                    .append("</figcaption></figure>\n");
        }
        return sb.append("</div>\n").toString();
    }

    static String downloads() {
        String v = Packager.numericVersion(), rel = REPO + "/releases/latest/download/";
        String[][] rows = {
                {"Windows 10 and 11 (x64)", "physics-gauntlet-" + v + ".msi", "Run the installer"},
                {"macOS (Apple silicon)", "physics-gauntlet-" + v + ".dmg", "Drag the app to Applications"},
                {"Linux (Debian, Ubuntu)", "physics-gauntlet_" + v + "_amd64.deb", "sudo apt install ./physics-gauntlet_" + v + "_amd64.deb"},
                {"Any OS with Java 21", "physics-gauntlet.jar", "java -jar physics-gauntlet.jar"}};
        StringBuilder sb = new StringBuilder("<h1>Download</h1>\n<p>The installers bring their own trimmed Java runtime; nothing "
                + "else is needed. The app never connects to the network.</p>\n<table>\n<thead><tr><th>Platform</th><th>File</th>"
                + "<th>Notes</th></tr></thead>\n<tbody>\n");
        for (String[] r : rows) {
            // commands are set as code, instructions as text
            String note = r[2].startsWith("sudo ") || r[2].startsWith("java ") ? "<code>" + esc(r[2]) + "</code>" : esc(r[2]);
            sb.append("<tr><td>").append(esc(r[0])).append("</td><td><a href=\"").append(esc(rel + r[1])).append("\">")
                    .append(esc(r[1])).append("</a></td><td>").append(note).append("</td></tr>\n");
        }
        sb.append("</tbody>\n</table>\n<p>All releases: <a href=\"").append(esc(REPO)).append("/releases\">").append(esc(REPO))
                .append("/releases</a>. The macOS and Windows builds are not code-signed, so the system asks once before ")
                .append("the first launch.</p>\n<h2>Build from source</h2>\n<pre><code>mvn -B verify\n")
                .append("java -jar app/target/physics-gauntlet.jar\n")
                .append("java -jar app/target/physics-gauntlet.jar --package          # app image for this OS\n")
                .append("java -jar app/target/physics-gauntlet.jar --package deb      # or msi, dmg, rpm …</code></pre>\n");
        return sb.toString();
    }

    // ------------------------------------------------------------------------------------------------- style

    /** A translucent token flattened over an opaque background. */
    private static int over(int argb, int bg) {
        double a = (argb >>> 24) / 255.0;
        int r = (int) Math.round(((argb >> 16) & 255) * a + ((bg >> 16) & 255) * (1 - a));
        int g = (int) Math.round(((argb >> 8) & 255) * a + ((bg >> 8) & 255) * (1 - a));
        int b = (int) Math.round((argb & 255) * a + (bg & 255) * (1 - a));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static String hex(int argb) { return String.format(Locale.ROOT, "#%06x", argb & 0xFFFFFF); }

    private static String vars(Theme t) {
        return "--bg:" + hex(t.bg) + ";--panel:" + hex(t.panelSolid) + ";--line:" + hex(over(t.hairlineStrong, t.bg))
                + ";--text:" + hex(t.text) + ";--muted:" + hex(t.textMuted) + ";--accent:" + hex(t.accent) + ";--on-accent:"
                + hex(t.textOnAccent) + ";";
    }

    static String css() {
        return "@font-face{font-family:Plex;src:url(fonts/IBMPlexSans-Regular.ttf)}\n"
                + "@font-face{font-family:Plex;font-weight:600;src:url(fonts/IBMPlexSans-SemiBold.ttf)}\n"
                + "@font-face{font-family:PlexMono;src:url(fonts/IBMPlexMono-Regular.ttf)}\n"
                + "@font-face{font-family:Chakra;font-weight:600;src:url(fonts/ChakraPetch-SemiBold.ttf)}\n"
                + ":root{" + vars(Theme.MISSION) + "color-scheme:dark}\n"
                + "@media (prefers-color-scheme:light){:root{" + vars(Theme.BLUEPRINT) + "color-scheme:light}}\n"
                + "*{box-sizing:border-box}img{max-width:100%;height:auto}\n"
                + "body{margin:0;background:var(--bg);color:var(--text);font:16px/1.6 Plex,system-ui,sans-serif}\n"
                + "a{color:var(--accent)}\n"
                + ".top{display:flex;flex-wrap:wrap;gap:16px;align-items:center;justify-content:space-between;padding:16px max(16px,4vw);border-bottom:1px solid var(--line)}\n"
                + ".brand{font:600 22px Chakra,Plex,sans-serif;color:var(--text);text-decoration:none;letter-spacing:.02em}\n"
                + "nav{display:flex;gap:20px}nav a{text-decoration:none;color:var(--muted)}nav a[aria-current]{color:var(--text);font-weight:600}\n"
                + "main{max-width:1180px;margin:0 auto;padding:24px 16px 48px}\n"
                + "h1,h2{font-family:Chakra,Plex,sans-serif;font-weight:600;line-height:1.2}h2{margin-top:40px;font-size:22px}\n"
                + ".hero{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(300px,100%),1fr));gap:32px;align-items:center}.hero>*{min-width:0}\n"
                + ".hero img{width:100%;height:auto;border:1px solid var(--line)}\n"
                + ".button{display:inline-block;padding:10px 18px;background:var(--accent);color:var(--on-accent);text-decoration:none;font-weight:600;margin-right:8px}\n"
                + ".button.secondary{background:transparent;color:var(--accent);border:1px solid var(--accent)}\n"
                + "table{width:100%;border-collapse:collapse;background:var(--panel)}\n"
                + "th,td{padding:10px 12px;border-bottom:1px solid var(--line);text-align:left;vertical-align:top;overflow-wrap:anywhere}\n"
                + "th{font-size:13px;letter-spacing:.06em;text-transform:uppercase;color:var(--muted);font-weight:600}\n"
                + ".num{text-align:right;white-space:nowrap}.muted{color:var(--muted)}\n"
                + "code,pre{font-family:PlexMono,monospace;font-size:14px}pre{background:var(--panel);padding:16px;overflow-x:auto;border:1px solid var(--line)}\n"
                + ".grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(320px,1fr));gap:20px}\n"
                + "figure{margin:0;background:var(--panel);border:1px solid var(--line)}figure img{display:block;width:100%;height:auto}\n"
                + "figcaption{padding:10px 12px;color:var(--muted);font-size:14px}\n"
                + "footer{max-width:1180px;margin:0 auto;padding:24px 16px;color:var(--muted);font-size:14px;border-top:1px solid var(--line)}\n"
                + "@media (max-width:700px){table,thead,tbody,tr,td,th{display:block}thead{display:none}td.num{text-align:left}}\n";
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
