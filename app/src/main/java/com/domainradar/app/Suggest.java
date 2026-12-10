package com.domainradar.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Builds candidate names from a keyword and checks them at the registry.
 *
 * House rules: two words at most, no hyphens, no digits, short and sayable. Candidates are built
 * in both directions (keyword + modifier and modifier + keyword), sorted shortest first, and the
 * run is capped so the check stays fast.
 */
public class Suggest {

    public interface Progress {
        void onProgress(int done, int total);
    }

    public static class Item {
        public String name = "";
        public String price;
        /** Buyer signal line, e.g. a company already running on another extension. */
        public String buyer;
        /** How many other extensions are registered, or -1 when not checked. */
        public int otherTaken = -1;
    }

    public static class Result {
        public int tried;
        public int available;
        public final List<Item> items = new ArrayList<>();
        public final List<String> samples = new ArrayList<>();
    }

    private static final String[] DESCRIPTIVE = {
            "hub", "lab", "labs", "works", "base", "core", "grid", "loop", "forge", "peak",
            "bay", "kit", "wave", "spark", "scale", "flow", "shift", "path", "stack", "craft",
            "point", "mark", "house", "yard", "spot", "zone", "nest", "mint", "lane", "node",
            "bolt", "byte", "camp", "deck", "field", "link", "mesh", "rail", "ring", "root"
    };
    private static final String[] PREFIX = {"get", "go", "my", "try", "use", "join", "hey"};
    private static final String[] ENDING = {"ly", "ify", "io"};

    public static final int MAX_TRIED = 48;
    public static final int MAX_RESULTS = 12;
    private static final int ENRICH = 4;

    /** Candidates for a keyword, shortest first, capped at MAX_TRIED. */
    public static List<String> candidates(String raw) {
        String k = raw.toLowerCase(Locale.US).replaceAll("[^a-z]", "");
        LinkedHashSet<String> set = new LinkedHashSet<>();
        if (k.length() < 3 || k.length() > 14) return new ArrayList<>();
        for (String m : DESCRIPTIVE) {
            set.add(k + m);
            set.add(m + k);
        }
        for (String p : PREFIX) set.add(p + k);
        for (String e : ENDING) set.add(k + e);

        List<String> out = new ArrayList<>();
        for (String s : set) {
            if (s.length() < 5 || s.length() > 18) continue;
            if (s.matches(".*(.)\\1{2,}.*")) continue;
            out.add(s + ".com");
        }
        Collections.sort(out, (a, b) -> a.length() != b.length()
                ? a.length() - b.length() : a.compareTo(b));
        return out.size() > MAX_TRIED ? new ArrayList<>(out.subList(0, MAX_TRIED)) : out;
    }

    public static Result run(String raw, Progress progress) {
        List<String> cands = candidates(raw);
        final Result res = new Result();
        res.tried = cands.size();
        if (cands.isEmpty()) return res;
        for (int i = 0; i < Math.min(4, cands.size()); i++) res.samples.add(cands.get(i));

        Prices.load();

        final List<Item> found = Collections.synchronizedList(new ArrayList<Item>());
        final AtomicInteger done = new AtomicInteger();
        final int total = cands.size();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        final CountDownLatch latch = new CountDownLatch(total);
        for (final String d : cands) {
            pool.execute(() -> {
                try {
                    if (Rdap.check(d).available()) {
                        Item it = new Item();
                        it.name = d;
                        it.price = Prices.price(d);
                        found.add(it);
                    }
                } catch (Exception ignored) {
                } finally {
                    int n = done.incrementAndGet();
                    if (progress != null) progress.onProgress(n, total);
                    latch.countDown();
                }
            });
        }
        try {
            latch.await(50, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        pool.shutdownNow();

        res.available = found.size();
        List<Item> items = new ArrayList<>(found);
        Collections.sort(items, Suggest::byLength);
        if (items.size() > MAX_RESULTS) items = new ArrayList<>(items.subList(0, MAX_RESULTS));

        // Enrich the shortest few so the buyer signal is on the ones he will actually look at.
        final int enrich = Math.min(ENRICH, items.size());
        if (enrich > 0) {
            ExecutorService p2 = Executors.newFixedThreadPool(enrich);
            final CountDownLatch l2 = new CountDownLatch(enrich);
            for (int i = 0; i < enrich; i++) {
                final Item it = items.get(i);
                p2.execute(() -> {
                    try {
                        Rdap.Multi m = Rdap.otherTlds(it.name);
                        it.otherTaken = m.taken.size();
                        if (!m.taken.isEmpty()) {
                            List<Buyers.Site> sites = Buyers.find(it.name, m.taken, 2);
                            for (Buyers.Site s : sites) {
                                if (s.parked) {
                                    it.buyer = "معروض للبيع على ." + s.tld;
                                    break;
                                }
                                if (s.title != null && !s.title.isEmpty()) {
                                    it.buyer = "شركة على ." + s.tld + ": " + s.title;
                                    break;
                                }
                            }
                            if (it.buyer == null) it.buyer = m.taken.size() + " امتداد تاني مسجل";
                        }
                    } catch (Exception ignored) {
                    } finally {
                        l2.countDown();
                    }
                });
            }
            try {
                l2.await(35, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
            p2.shutdownNow();
            // Names with no other extension taken come first, then shortest.
            Collections.sort(items, (a, b) -> {
                int ac = a.otherTaken == 0 ? 0 : 1;
                int bc = b.otherTaken == 0 ? 0 : 1;
                if (ac != bc) return ac - bc;
                return byLength(a, b);
            });
        }
        res.items.addAll(items);
        return res;
    }

    private static int byLength(Item a, Item b) {
        return a.name.length() != b.name.length()
                ? a.name.length() - b.name.length() : a.name.compareTo(b.name);
    }
}
