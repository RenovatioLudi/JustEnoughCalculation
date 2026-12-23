package gtnhqol.justenoughcalculation.nbt;

import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

/** The 1.7.10 tag list as JEC used it: a list of compounds or of strings. */
public final class NBTTagList {

    final JsonArray json;

    public NBTTagList() {
        this(new JsonArray());
    }

    NBTTagList(JsonArray json) {
        this.json = json;
    }

    public void appendTag(NBTTagCompound tag) {
        json.add(tag.json);
    }

    public void appendTag(String value) {
        json.add(value);
    }

    public int tagCount() {
        return json.size();
    }

    public NBTTagCompound getCompoundTagAt(int i) {
        JsonElement e = json.get(i);
        return e.isJsonObject() ? new NBTTagCompound(e.getAsJsonObject()) : new NBTTagCompound();
    }

    public String getStringTagAt(int i) {
        JsonElement e = json.get(i);
        return e.isJsonPrimitive() ? e.getAsString() : "";
    }

    public Stream<NBTTagCompound> compounds() {
        return IntStream.range(0, tagCount()).mapToObj(this::getCompoundTagAt);
    }
}
