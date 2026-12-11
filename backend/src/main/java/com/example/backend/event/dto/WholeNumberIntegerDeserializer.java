package com.example.backend.event.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.exc.InvalidFormatException;

public class WholeNumberIntegerDeserializer extends ValueDeserializer<Integer> {

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) {
        if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
            throw InvalidFormatException.from(
                    parser,
                    "Value must be a whole number integer",
                    parser.getText(),
                    Integer.class
            );
        }

        JsonParser.NumberType numberType = parser.getNumberType();
        if (numberType != JsonParser.NumberType.INT && numberType != JsonParser.NumberType.LONG) {
            throw InvalidFormatException.from(
                    parser,
                    "Integer value is out of supported range",
                    parser.getNumberValue(),
                    Integer.class
            );
        }

        long numericValue = parser.getLongValue();
        if (numericValue < Integer.MIN_VALUE || numericValue > Integer.MAX_VALUE) {
            throw InvalidFormatException.from(
                    parser,
                    "Integer value is out of 32-bit signed range",
                    numericValue,
                    Integer.class
            );
        }
        return (int) numericValue;
    }
}
