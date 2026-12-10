package dev.nxnative.android;

import java.io.File;
import java.io.IOException;
import java.util.Map;

/**
 * FE Weave Native: a one-version folder, exefs/ and romfs/ (or romfs.bin) at its top, the loose layout PC emulators (Eden, Eglantine) load a game from, arranged
 * in place as the dump Prepare starts from. Its main's build ID says which version of the profile it is (Profile.buildMap), so its exefs/ and RomFS go to
 * updates/&lt;that version&gt;/ (an update-only "merged" dump, DumpLayout), or base/ for version 0. Only renames inside the folder: nothing is copied (a RomFS of
 * 28 GB stays where it is on the storage), and a rename that fails puts back what was moved. The folder keeps working for nothing else that wants the loose
 * layout afterwards, so the launcher asks first (MainActivity.added).
 */
final class VersionFolder {
    private VersionFolder() {}

    /** Whether a folder is one version's files: exefs/main and exefs/main.npdm and a RomFS at its top, and no base/ or updates/ beside them */
    static boolean is(File g) {
        if (g == null || !g.isDirectory() || Nup.isNup(g)) return false;
        if (new File(g, "base").exists() || new File(g, "updates").exists()) return false;
        return new File(g, "exefs/main").isFile() && new File(g, "exefs/main.npdm").isFile() && Pack.romfsIn(g) != null;
    }

    /** The profile's version whose main has this folder's build ID; -1 when none does (another version or build of the game) or it cannot be read */
    static long version(File g, Profile p) {
        if (p == null) return -1;
        String bid;
        try { bid = DumpCheck.nsoBuildId(new File(g, "exefs/main")); } catch (IOException e) { return -1; }
        for (Map.Entry<Long, Map<String, String>> e : p.buildMap().entrySet()) {
            String want = e.getValue().get("main");   // (game.tsv keeps the first 16 bytes; nsoBuildId gives all 32)
            if (want != null && !want.isEmpty() && bid.startsWith(want)) return e.getKey();
        }
        return -1;
    }

    /** Where version v goes in the dump: "base" or "updates/&lt;v&gt;" */
    static String target(long v) { return v == 0 ? "base" : "updates/" + v; }

    /** Moves exefs/ and the RomFS (romfs/ or romfs.bin) into target(v). IOException with why when it cannot; then nothing has moved */
    static void arrange(File g, long v) throws IOException {
        File romfs = Pack.romfsIn(g), exefs = new File(g, "exefs");
        if (!is(g) || romfs == null) throw new IOException(g.getName() + " is no longer one version's folder (exefs/ and romfs/)");
        File to = new File(g, target(v));
        if (to.exists()) throw new IOException(to + " exists already");
        if (!to.mkdirs()) throw new IOException("cannot make " + to + " (storage access?)");
        File exTo = new File(to, "exefs"), rfTo = new File(to, romfs.getName());
        if (!exefs.renameTo(exTo)) { undoDirs(g, to); throw new IOException("cannot move " + exefs + " to " + exTo); }
        if (!romfs.renameTo(rfTo)) {
            boolean back = exTo.renameTo(exefs);
            if (back) undoDirs(g, to);
            throw new IOException("cannot move " + romfs + " to " + rfTo + (back ? "" : "; exefs/ is now in " + exTo));
        }
    }

    /** Removes the empty folders arrange made (to and, for an update, updates/) */
    private static void undoDirs(File g, File to) {
        to.delete();
        File ups = new File(g, "updates");
        String[] l = ups.list();
        if (l != null && l.length == 0) ups.delete();
    }
}
