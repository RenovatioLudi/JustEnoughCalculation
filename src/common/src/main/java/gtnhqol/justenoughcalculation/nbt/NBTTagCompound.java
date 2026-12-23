package gtnhqol.justenoughcalculation.nbt;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * The 1.7.10 tag compound as JEC used it, kept as the JSON it is saved as. A missing key reads as 0, false, "" or empty,
 * like the original.
 */
public final class NBTTagCompound {

    final JsonObject json;

    public NBTTagCompound() {
        this(new JsonObject());
    }

    public NBTTagCompound(JsonObject json) {
        this.json = json;
    }

    public JsonObject json() {
        return json;
    }

    public boolean hasKey(String key) {
        return json.has(key);
    }

    private JsonPrimitive primitive(String key) {
        JsonElement e = json.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsJsonPrimitive() : null;
    }

    public String getString(String key) {
        JsonPrimitive p = primitive(key);
        return p == null ? "" : p.getAsString();
    }

    public long getLong(String key) {
        JsonPrimitive p = primitive(key);
        if (p == null) return 0;
        if (p.isBoolean()) return p.getAsBoolean() ? 1 : 0;
        try {
            return p.getAsBigDecimal().longValue();
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public int getInteger(String key) {
        return (int) getLong(key);
    }

    public boolean getBoolean(String key) {
        JsonPrimitive p = primitive(key);
        if (p != null && p.isBoolean()) return p.getAsBoolean();
        return getLong(key) != 0;
    }

    public NBTTagCompound getCompoundTag(String key) {
        JsonElement e = json.get(key);
        return e != null && e.isJsonObject() ? new NBTTagCompound(e.getAsJsonObject()) : new NBTTagCompound();
    }

    public NBTTagList getTagList(String key) {
        JsonElement e = json.get(key);
        return e != null && e.isJsonArray() ? new NBTTagList(e.getAsJsonArray()) : new NBTTagList();
    }

    public void setString(String key, String value) {
        json.addProperty(key, value);
    }

    public void setLong(String key, long value) {
        json.addProperty(key, value);
    }

    public void setInteger(String key, int value) {
        json.addProperty(key, value);
    }

    public void setBoolean(String key, boolean value) {
        json.addProperty(key, value);
    }

    public void setTag(String key, NBTTagCompound value) {
        json.add(key, value.json);
    }

    public void setTag(String key, NBTTagList value) {
        json.add(key, value.json);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof NBTTagCompound c && json.equals(c.json);
    }

    @Override
    public int hashCode() {
        return json.hashCode();
    }

    @Override
    public String toString() {
        return json.toString();
    }
}
