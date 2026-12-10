package com.domainradar.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Local, transparent scoring of a domain name.
 * It is a screening aid, not a market valuation: it never claims a dollar figure.
 */
public class Appraisal {

    private static final Set<String> WORDS = new HashSet<>(Arrays.asList(
            "app", "auto", "bank", "base", "bay", "bike", "bio", "book", "box", "brand", "build", "buy",
            "car", "care", "cash", "city", "clean", "cloud", "club", "coach", "code", "coffee", "coin",
            "craft", "crypto", "data", "deal", "design", "digital", "domain", "door", "drive", "eco",
            "edge", "energy", "estate", "event", "farm", "fast", "finance", "fit", "food", "forge", "free",
            "fresh", "fund", "game", "garden", "gear", "gift", "global", "gold", "green", "group", "guide",
            "gym", "health", "help", "home", "host", "hotel", "house", "hub", "idea", "insure", "invest",
            "job", "key", "kids", "lab", "land", "law", "lead", "learn", "life", "light", "link", "live",
            "local", "log", "ly", "mail", "market", "media", "med", "mind", "money", "move", "music",
            "name", "nest", "net", "new", "news", "now", "offer", "online", "open", "pack", "pay", "peak",
            "pet", "photo", "pixel", "plan", "play", "plus", "power", "pro", "property", "quick", "rent",
            "ride", "safe", "sale", "save", "school", "sea", "secure", "sell", "service", "shop", "simple",
            "site", "smart", "soft", "solar", "space", "spark", "sport", "star", "start", "store", "studio",
            "style", "supply", "support", "sure", "tax", "tea", "team", "tech", "tool", "top", "tour",
            "trade", "train", "travel", "tree", "trip", "trust", "value", "vault", "venture", "view",
            "villa", "web", "well", "wise", "work", "world", "yard", "yoga", "zone"));

    private static final String[] TRADEMARKS = {
            "google", "apple", "amazon", "meta", "facebook", "tesla", "nike", "adidas", "microsoft",
            "netflix", "tiktok", "uber", "paypal", "stripe", "openai", "chatgpt", "youtube", "instagram"};

    public static class Result {
        public int score;
        public final List<String> notes = new ArrayList<>();
        public boolean trademark;
    }

    public static Result score(String raw) {
        Result res = new Result();
        String d = Rdap.normalize(raw);
        int dot = d.lastIndexOf('.');
        if (dot <= 0) {
            res.notes.add("اكتب الاسم مع الامتداد، مثال: myname.com");
            return res;
        }
        String label = d.substring(0, dot);
        String tld = d.substring(dot + 1);
        int s = 50;

        if (tld.equals("com")) { s += 12; res.notes.add(".com: الامتداد الأقوى للبيع السريع"); }
        else if (tld.equals("net") || tld.equals("org")) { s += 4; res.notes.add("." + tld + ": امتداد معروف لكن أضعف من .com"); }
        else { s -= 4; res.notes.add("." + tld + ": امتداد أقل طلباً، سعره عند البيع أقل"); }

        int len = label.length();
        if (len <= 6) { s += 16; res.notes.add("قصير جداً (" + len + " حرف) — سهل الحفظ"); }
        else if (len <= 10) { s += 12; res.notes.add("طول مناسب (" + len + " حرف)"); }
        else if (len <= 14) { s += 4; res.notes.add("طول مقبول (" + len + " حرف)"); }
        else if (len <= 18) { res.notes.add("طويل نسبياً (" + len + " حرف)"); }
        else { s -= 12; res.notes.add("طويل جداً (" + len + " حرف)"); }

        if (label.contains("-")) { s -= 14; res.notes.add("به شرطة (-): يقلل قيمته عند البيع"); }
        if (label.matches(".*\\d.*")) { s -= 10; res.notes.add("به أرقام: أصعب في النطق والكتابة"); }
        if (label.endsWith("si")) { s -= 12; res.notes.add("ينتهي بـ si: مرفوض حسب قواعدك"); }

        boolean whole = WORDS.contains(label);
        int parts = splitWords(label);
        if (whole) { s += 10; res.notes.add("كلمة إنجليزية واحدة واضحة"); }
        else if (parts == 2) { s += 8; res.notes.add("كلمتان واضحتان"); }
        else if (parts == 0) { s -= 4; res.notes.add("لا يتكون من كلمات واضحة (اسم مُختلق)"); }

        int vowels = 0;
        for (char c : label.toCharArray()) if ("aeiouy".indexOf(c) >= 0) vowels++;
        if (len > 0 && vowels * 100 / len < 20) { s -= 6; res.notes.add("حروف متحركة قليلة: صعب النطق"); }

        for (String t : TRADEMARKS) {
            if (label.contains(t)) {
                res.trademark = true;
                s -= 30;
                res.notes.add("يحتوي اسم علامة تجارية: خطر قانوني — ابتعد");
                break;
            }
        }

        res.score = Math.max(0, Math.min(100, s));
        return res;
    }

    /** How many dictionary words the label splits into (2 when it splits cleanly in two). */
    private static int splitWords(String label) {
        String l = label.toLowerCase(Locale.US);
        for (int i = 2; i <= l.length() - 2; i++) {
            if (WORDS.contains(l.substring(0, i)) && WORDS.contains(l.substring(i))) return 2;
        }
        return 0;
    }
}
