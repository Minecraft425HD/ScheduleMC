package de.rolandsw.schedulemc.region;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import de.rolandsw.schedulemc.npc.crime.prison.PrisonCell;

import java.io.IOException;

/**
 * Liest Gefängniszellen wieder als {@link PrisonCell}: Ohne diesen Adapter wird jede Teilfläche eines Plots
 * als {@link PlotArea} geladen und das Gefängnis hätte nach einem Neustart keine Zellen mehr.
 */
public final class PlotAreaAdapterFactory implements TypeAdapterFactory {

    @Override
    @SuppressWarnings("unchecked")
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        if (type.getRawType() != PlotArea.class) {
            return null;
        }
        TypeAdapter<PlotArea> area = (TypeAdapter<PlotArea>) gson.getDelegateAdapter(this, type);
        TypeAdapter<PrisonCell> cell = gson.getAdapter(PrisonCell.class);
        return (TypeAdapter<T>) new TypeAdapter<PlotArea>() {
            @Override
            public void write(JsonWriter out, PlotArea value) throws IOException {
                if (value instanceof PrisonCell prisonCell) {
                    cell.write(out, prisonCell);
                } else {
                    area.write(out, value);
                }
            }

            @Override
            public PlotArea read(JsonReader in) {
                JsonElement json = JsonParser.parseReader(in);
                if (json.isJsonNull()) {
                    return null;
                }
                return json.getAsJsonObject().has("cellNumber") ? cell.fromJsonTree(json) : area.fromJsonTree(json);
            }
        };
    }
}
