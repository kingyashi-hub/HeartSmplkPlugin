package com.kingyashi.heartsmplkbykingyashi;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The authoritative record of who owns each heart. Saved to registry.yml after every change. */
public class Registry {
    public record Entry(String serial, String owner, String ownerName) {}

    private final File file;
    private final YamlConfiguration data;

    public Registry(File folder) {
        folder.mkdirs();
        file = new File(folder, "registry.yml");
        data = YamlConfiguration.loadConfiguration(file);
    }

    /** Null means the heart is available. An empty owner means one claimable item exists. */
    public Entry entry(Heart h) {
        String base = "hearts." + h.id();
        if (!data.contains(base + ".serial")) return null;
        return new Entry(data.getString(base + ".serial", ""), data.getString(base + ".owner", ""),
                data.getString(base + ".name", ""));
    }

    public boolean owns(Player p, Heart h) {
        Entry e = entry(h);
        return e != null && e.owner().equals(p.getUniqueId().toString());
    }

    public List<Heart> owned(Player p) {
        List<Heart> list = new ArrayList<>();
        for (Heart h : Heart.values()) if (owns(p, h)) list.add(h);
        return list;
    }

    /** The heart F and Shift+F use, or null if the player has none. */
    public Heart active(Player p) {
        Heart chosen = Heart.byId(data.getString("active." + p.getUniqueId()));
        if (chosen != null && owns(p, chosen)) return chosen;
        List<Heart> mine = owned(p);
        return mine.isEmpty() ? null : mine.get(0);
    }

    public void select(Player p, Heart h) {
        data.set("active." + p.getUniqueId(), h.id());
        save();
    }

    public boolean had(UUID id, Heart h) {
        return data.getStringList("got." + id).contains(h.id());
    }

    public void assign(Heart h, Player p) {
        Entry old = entry(h);
        String serial = old == null ? UUID.randomUUID().toString() : old.serial();
        List<String> got = data.getStringList("got." + p.getUniqueId());
        if (!got.contains(h.id())) got.add(h.id());
        data.set("got." + p.getUniqueId(), got);
        write(h, serial, p.getUniqueId().toString(), p.getName());
    }

    /** Makes a fresh serial for a dropped item, which kills every older copy. */
    public String release(Heart h) {
        String serial = UUID.randomUUID().toString();
        write(h, serial, "", "");
        return serial;
    }

    public void revoke(Heart h) {
        data.set("hearts." + h.id(), null);
        save();
    }

    /** True only the first time a player is given a starter heart. */
    public boolean firstHeart(Player p) {
        String key = "joined." + p.getUniqueId();
        if (data.getBoolean(key)) return false;
        data.set(key, true);
        save();
        return true;
    }

    private void write(Heart h, String serial, String owner, String name) {
        data.set("hearts." + h.id() + ".serial", serial);
        data.set("hearts." + h.id() + ".owner", owner);
        data.set("hearts." + h.id() + ".name", name);
        save();
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save registry.yml", e);
        }
    }
}
