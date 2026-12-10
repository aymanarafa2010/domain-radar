package com.domainradar.app;

/** One row in a list card. */
public class Row {
    public String name = "";
    public String meta = "";
    public String note = "";
    public String pill = "";
    public String chip = "";
    public int score = -1;
    public Object tag;

    public Row(String name) {
        this.name = name;
    }

    public Row(String name, String meta) {
        this.name = name;
        this.meta = meta;
    }
}
