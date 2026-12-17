import dev.vibe.client.core.*;
import java.nio.file.*;

public class CoreTest {
    static int failed = 0, total = 0;
    static void check(boolean ok, String name) {
        total++; if (!ok) failed++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
    }
    public static void main(String[] a) throws Exception {
        Feature fps = () -> "hud.fps";
        var r = new FeatureRegistry<Feature>();
        r.register(fps);
        check(r.all().size() == 1, "registers a feature");
        try { r.register(fps); check(false, "rejects duplicate id"); } catch (IllegalArgumentException e) { check(true, "rejects duplicate id"); }
        try { r.register(() -> "Bad ID!"); check(false, "rejects invalid id"); } catch (IllegalArgumentException e) { check(true, "rejects invalid id"); }

        Path dir = Files.createTempDirectory("vibe"), f = dir.resolve("cfg/features.json");
        var c = new ConfigManager(f);
        c.load();
        check(c.get(fps).enabled, "missing file gives defaults");
        c.get(fps).x = 0.5; c.save();
        var d = new ConfigManager(f); d.load();
        check(d.get(fps).x == 0.5, "save and reload round-trips");
        d.save();
        check(Files.exists(f.resolveSibling("features.json.bak")), "save creates backup");
        Files.writeString(f, "{\"hud.fps\":{\"x\":99,\"scale\":-3}}"); d.load();
        check(d.get(fps).x == 1 && d.get(fps).scale == 0.5, "out-of-range values are clamped");
        Files.writeString(f, "{\"hud.fps\":{\"x\":NaN}}"); d.load();
        check(Double.isFinite(d.get(fps).x), "NaN never reaches the renderer");
        Files.writeString(f, "{\"hud.fps\":{\"x\":\"banana\"},\"hud.cps\":{\"x\":0.3}}"); d.load();
        check(d.get(fps).x == 0.01 && d.get(() -> "hud.cps").x == 0.3, "one bad entry doesn't wipe the others");
        Files.writeString(f, "{ truncated"); d.load();
        check(!Files.exists(f), "corrupt file is moved aside");
        try (var s = Files.list(f.getParent())) {
            check(s.anyMatch(p -> p.getFileName().toString().contains(".corrupt-")), "corrupt file is preserved");
        }
        Path pf = Files.createTempDirectory("vibe-profiles").resolve("features.json");
        var p = new ConfigManager(pf);
        p.load(); p.get(fps).x = 0.2; p.save();
        p.create("My PvP");
        check(p.profile().equals("My PvP") && p.get(fps).x == 0.2, "new profile starts as a copy and becomes active");
        p.get(fps).x = 0.7;
        p.switchTo("Default");
        check(p.get(fps).x == 0.2, "editing a custom profile leaves Default alone");
        p.switchTo("My PvP");
        var again = new ConfigManager(pf); again.restore(); again.load();
        check(again.profile().equals("My PvP") && again.get(fps).x == 0.7, "active profile is remembered after a restart");
        check(again.profiles().contains("My PvP"), "custom profiles are remembered after a restart");
        check(p.problem("my pvp", null) != null, "duplicate names are refused, any case");
        check(p.problem("pvp", null) != null, "built-in names are refused");
        check(p.problem("../evil", null) != null && p.problem("a/b", null) != null && p.problem("", null) != null, "unsafe or empty names are refused");
        p.rename("My PvP", "Duels");
        check(p.profile().equals("Duels") && p.get(fps).x == 0.7 && !p.profiles().contains("My PvP"), "rename keeps the settings");
        p.rename("Duels", "DUELS");
        check(p.profiles().contains("DUELS") && p.get(fps).x == 0.7, "case-only rename works");
        try { p.delete("Default"); check(false, "built-ins can't be deleted"); } catch (IllegalArgumentException e) { check(true, "built-ins can't be deleted"); }
        p.delete("DUELS");
        check(p.profile().equals("Default") && !p.profiles().contains("DUELS"), "deleting the active profile falls back to Default");
        check(Files.exists(pf.resolveSibling("features-custom-duels.json.deleted")), "deleted profile is recoverable");

        System.out.println("\n" + (total - failed) + "/" + total + " passed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
