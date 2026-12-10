package dev.nxnative.android;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * FE Weave Native: a one-version folder, exefs/ and romfs/ (or romfs.bin) at its top, the loose layout PC emulators (Eden, Eglantine) load a game from, arranged
 * in place as the dump Prepare starts from. Its main's build ID says which version of the profile it is (Profile.buildMap), so its exefs/ and RomFS go to
 * updates/&lt;that version&gt;/ (an update-only "merged" dump, DumpLayout), or base/ for version 0.
 * <p>
 * Nothing is ever copied: a folder is renamed whole (instant), and where the storage refuses that, each file is renamed into place on its own, with progress.
 * A move cut short (the app closed, the phone restarted, a file manager stopped half way) is finished by arranging again: what is still at the top is merged
 * into the target, the file at the top winning (a rename never leaves a file half written, a copy that was cut short does), and the launcher offers it again
 * for such a folder (pending).
 */
final class VersionFolder {
    private VersionFolder() {}

    /** What arrange is doing, for the launcher's progress window (called from arrange's thread) */
    interface Progress {
        /** what: the part being moved ("exefs", "romfs"); done / total files, total -1 while it is still counting or for a whole-folder rename */
        void at(String what, long done, long total);
    }

    private static final String[] PARTS = {"exefs", "romfs", "romfs.bin"};

    /** Whether a folder still has loose parts (exefs/, romfs/ or romfs.bin at its top) of a game whose code is there or already in base/ or an update */
    static boolean pending(File g) {
        if (g == null || !g.isDirectory() || Nup.isNup(g)) return false;
        boolean loose = false;
        for (String p : PARTS) loose |= new File(g, p).exists();
        return loose && mainOf(g) != null && (new File(g, "exefs").isDirectory() || Pack.romfsIn(g) != null);
    }

    /** The folder's main: the loose exefs/main, else base/ or an update's (a move cut short after exefs/ went) */
    static File mainOf(File g) {
        File f = new File(g, "exefs/main");
        if (f.isFile()) return f;
        List<File> c = new ArrayList<>();
        c.add(new File(g, "base/exefs/main"));
        File[] ups = new File(g, "updates").listFiles(File::isDirectory);
        if (ups != null) for (File u : ups) c.add(new File(u, "exefs/main"));
        for (File m : c) if (m.isFile()) return m;
        return null;
    }

    /** The profile's version whose main has this folder's build ID; -1 when none does (another version or build of the game) or it cannot be read */
    static long version(File g, Profile p) {
        File main = mainOf(g);
        if (p == null || main == null) return -1;
        String bid;
        try { bid = DumpCheck.nsoBuildId(main); } catch (IOException e) { return -1; }
        for (Map.Entry<Long, Map<String, String>> e : p.buildMap().entrySet()) {
            String want = e.getValue().get("main");   // (game.tsv keeps the first 16 bytes; nsoBuildId gives all 32)
            if (want != null && !want.isEmpty() && bid.startsWith(want)) return e.getKey();
        }
        return -1;
    }

    /** Where version v goes in the dump: "base" or "updates/&lt;v&gt;" */
    static String target(long v) { return v == 0 ? "base" : "updates/" + v; }

    /** Moves the loose exefs/ and RomFS into target(v), merging into what an earlier move left there. IOException with why; what moved stays moved (arrange again) */
    static void arrange(File g, long v, Progress pr) throws IOException {
        File to = new File(g, target(v));
        if (!to.isDirectory() && !to.mkdirs()) throw new IOException("cannot make " + to + " (storage access?)");
        for (String p : PARTS) {
            File src = new File(g, p), dst = new File(to, p);
            if (!src.exists()) continue;
            if (!dst.exists()) {   // the usual case: one rename
                pr.at(p, 0, -1);
                if (src.renameTo(dst)) continue;
            }
            if (src.isFile()) {   // romfs.bin: a file over a partial one
                pr.at(p, 0, 1);
                if (!dst.delete() && dst.exists() || !src.renameTo(dst)) throw new IOException("cannot move " + src + " to " + dst);
                pr.at(p, 1, 1);
                continue;
            }
            pr.at(p, 0, -1);
            List<String> files = new ArrayList<>();
            list(src, "", files);
            long done = 0, n = files.size(), last = 0;
            for (String rel : files) {
                File a = new File(src, rel), b = new File(dst, rel);
                File dir = b.getParentFile();
                if (dir != null && !dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot make " + dir);
                if (b.exists() && !b.delete()) throw new IOException("cannot replace " + b);
                if (!a.renameTo(b)) throw new IOException("cannot move " + a + " to " + b);
                done++;
                long t = System.nanoTime();
                if (t - last > 100_000_000L || done == n) { pr.at(p, done, n); last = t; }
            }
            prune(src);
        }
    }

    private static void list(File dir, String rel, List<String> out) throws IOException {
        File[] l = dir.listFiles();
        if (l == null) throw new IOException("cannot list " + dir);
        for (File f : l) {
            String r = rel.isEmpty() ? f.getName() : rel + "/" + f.getName();
            if (f.isDirectory()) list(f, r, out); else out.add(r);
        }
    }

    /** Deletes the empty folders a per-file move leaves (deepest first); one that still holds a file stays */
    private static void prune(File dir) {
        File[] l = dir.listFiles();
        if (l != null) for (File f : l) if (f.isDirectory()) prune(f);
        dir.delete();
    }
}
