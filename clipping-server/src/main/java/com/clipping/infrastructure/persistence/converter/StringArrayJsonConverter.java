package com.clipping.infrastructure.persistence.converter;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;

@Converter
public class StringArrayJsonConverter implements AttributeConverter<String[], String> {

    private static final Gson GSON = new Gson();

    @Override
    public String convertToDatabaseColumn(String[] attribute) {
        if (attribute == null) return null;
        return GSON.toJson(Arrays.asList(attribute));
    }

    @Override
    public String[] convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        Type type = new TypeToken<List<String>>() {}.getType();
        List<String> list = GSON.fromJson(dbData, type);
        return list == null ? null : list.toArray(new String[0]);
    }
}
