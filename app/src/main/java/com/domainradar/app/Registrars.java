package com.domainradar.app;

/** Registrar search links. Prices are read live from the Porkbun pricing API. */
public class Registrars {

    public static class Reg {
        public final String name;
        public final String template;
        public final String note;

        Reg(String name, String template, String note) {
            this.name = name;
            this.template = template;
            this.note = note;
        }

        public String url(String domain) {
            return template.replace("{d}", domain);
        }
    }

    public static final Reg PORKBUN = new Reg("Porkbun",
            "https://porkbun.com/checkout/search?q={d}", "سعر مباشر من API");

    public static final Reg[] ALL = {
            PORKBUN,
            new Reg("Spaceship", "https://www.spaceship.com/domain-search/?query={d}", "غالباً أرخص سنة أولى"),
            new Reg("Dynadot", "https://www.dynadot.com/domain/search?domain={d}", "قارن السعر"),
            new Reg("Namecheap", "https://www.namecheap.com/domains/registration/results/?domain={d}", "قارن السعر")
    };
}
